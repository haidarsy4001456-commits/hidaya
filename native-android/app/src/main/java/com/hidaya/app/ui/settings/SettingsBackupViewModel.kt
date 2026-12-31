package com.hidaya.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hidaya.app.data.backup.BackupManager
import com.hidaya.app.data.backup.BackupValidationResult
import com.hidaya.app.data.backup.BackupValidator
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.HapticStrength
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.prefs.RingFinish
import com.hidaya.app.data.repository.ReminderRepository
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import com.hidaya.app.reminders.ReminderScheduler
import com.hidaya.app.widget.HidayaCounterWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class SettingsBackupViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferencesDataStore: PreferencesDataStore,
    private val backupManager: BackupManager,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    val reminders: StateFlow<List<ReminderEntity>> = reminderRepository.observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private val _validationResult = MutableStateFlow<BackupValidationResult?>(null)
    val validationResult: StateFlow<BackupValidationResult?> = _validationResult.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(themeMode = mode) }
        }
    }

    fun setRingFinish(finish: RingFinish) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(ringFinish = finish) }
        }
    }

    fun setNumeralStyle(style: NumeralStyle) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(numeralStyle = style) }
            HidayaCounterWidget.refreshAll(appContext)
        }
    }

    fun setPrayerAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            var updatedSettings = preferences.value.prayerSettings
            preferencesDataStore.update { current ->
                updatedSettings = current.prayerSettings.copy(alertsEnabled = enabled)
                current.copy(prayerSettings = updatedSettings)
            }
            val city = IslamicCitiesCatalog.findById(updatedSettings.cityId).withCoordinatesOverride(
                updatedSettings.customLat,
                updatedSettings.customLng,
                updatedSettings.customLocationLabel
            )
            val today = LocalDate.now()
            val cached = if (updatedSettings.sourceMode == PrayerSourceMode.ONLINE) {
                OnlinePrayerSyncService.loadCached(appContext, city, today, updatedSettings.asrHanafi)
            } else {
                null
            }
            val daily = cached ?: PrayerTimesEngine.calculateDaily(
                city = city,
                date = today,
                asrHanafi = updatedSettings.asrHanafi
            )
            reminderScheduler.scheduleDailyPrayers(daily, updatedSettings)
        }
    }

    fun setAthkarAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val targets = reminders.value.filter {
                it.id == "rem-morning" ||
                    it.id == "rem-evening" ||
                    it.title.contains("أذكار الصباح") ||
                    it.title.contains("أذكار المساء")
            }
            if (targets.isEmpty()) {
                _statusMessage.value = "يمكنك إضافة تذكيرات الأذكار من شاشة التنبيهات."
            } else {
                targets.forEach { rem ->
                    reminderRepository.saveReminder(rem.copy(enabled = enabled))
                }
                _statusMessage.value = if (enabled) {
                    "تم تفعيل تنبيهات أذكار الصباح والمساء."
                } else {
                    "تم إيقاف تنبيهات أذكار الصباح والمساء."
                }
            }
        }
    }

    fun setFridaySalawatEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(fridaySalawatEnabled = enabled) }
            reminderScheduler.scheduleFridaySalawat(enabled)
            _statusMessage.value = if (enabled) {
                "تم تفعيل تذكير الصلاة على النبي يوم الجمعة."
            } else {
                "تم إيقاف تذكير الصلاة على النبي يوم الجمعة."
            }
        }
    }

    fun setHapticStrength(strength: HapticStrength) {
        viewModelScope.launch {
            preferencesDataStore.update {
                it.copy(hapticStrength = strength, hapticEnabled = strength != HapticStrength.OFF)
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(soundEnabled = enabled) }
        }
    }

    fun setVolumeKeysEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(volumeKeysEnabled = enabled) }
        }
    }

    fun setAutoAdvanceWird(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(autoAdvanceWird = enabled) }
        }
    }

    fun updateDailyGoals(dhikrGoal: Int, salawatGoal: Int) {
        viewModelScope.launch {
            preferencesDataStore.update {
                it.copy(
                    dailyDhikrGoal = dhikrGoal.coerceIn(10, 10000),
                    dailySalawatGoal = salawatGoal.coerceIn(10, 10000)
                )
            }
            _statusMessage.value = "تم حفظ الأهداف اليومية."
        }
    }

    fun prepareExport() {
        viewModelScope.launch {
            val json = backupManager.exportJson()
            _exportedJson.value = json
            _statusMessage.value = "تم تجهيز نسخة احتياطية JSON v2."
        }
    }

    fun clearExportBuffer() {
        _exportedJson.value = null
    }

    fun validateBackupJson(rawJson: String) {
        _validationResult.value = BackupValidator.validate(rawJson)
    }

    fun applyValidatedBackup(replaceAll: Boolean) {
        val payload = _validationResult.value?.payload ?: return
        viewModelScope.launch {
            backupManager.importBackup(payload, replaceAll)
            _validationResult.value = null
            _statusMessage.value = if (replaceAll) {
                "تم استبدال البيانات بالنسخة الاحتياطية بنجاح."
            } else {
                "تم دمج بيانات النسخة الاحتياطية بنجاح."
            }
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }
}
