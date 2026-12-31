package com.hidaya.app.ui.reminders

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hidaya.app.data.local.ReminderAlertMode
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.PrayerSettingsConfig
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.prefs.QuietHoursConfig
import com.hidaya.app.data.prefs.SalawatScheduleConfig
import com.hidaya.app.data.repository.ReminderRepository
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import com.hidaya.app.reminders.ReminderScheduler
import com.hidaya.app.reminders.TtsAudioService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class RemindersViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val reminderRepository: ReminderRepository,
    private val preferencesDataStore: PreferencesDataStore,
    private val scheduler: ReminderScheduler,
    private val audioService: TtsAudioService
) : ViewModel() {

    val reminders: StateFlow<List<ReminderEntity>> = reminderRepository.observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<AppPreferences> = preferencesDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            reminderRepository.saveReminder(reminder.copy(enabled = !reminder.enabled))
        }
    }

    fun addReminder(
        title: String,
        spokenText: String,
        timeHHMM: String,
        daysOfWeek: List<Int>,
        alertMode: ReminderAlertMode
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safeDays = daysOfWeek.distinct().sorted().ifEmpty { listOf(0, 1, 2, 3, 4, 5, 6) }
        val cleanSpoken = spokenText.trim().ifEmpty { cleanTitle }
        viewModelScope.launch {
            val entity = ReminderEntity(
                id = "rem-${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                spokenText = cleanSpoken,
                timeHHMM = timeHHMM,
                daysOfWeek = safeDays,
                enabled = true,
                alertMode = alertMode
            )
            reminderRepository.saveReminder(entity)
        }
    }

    fun updateReminder(
        reminder: ReminderEntity,
        newTitle: String,
        newText: String,
        newTime: String,
        newDays: List<Int>,
        newAlertMode: ReminderAlertMode
    ) {
        val cleanTitle = newTitle.trim().ifEmpty { reminder.title }
        val safeDays = newDays.distinct().sorted().ifEmpty { listOf(0, 1, 2, 3, 4, 5, 6) }
        viewModelScope.launch {
            reminderRepository.saveReminder(
                reminder.copy(
                    title = cleanTitle,
                    spokenText = newText.trim().ifEmpty { cleanTitle },
                    timeHHMM = newTime,
                    daysOfWeek = safeDays,
                    alertMode = newAlertMode
                )
            )
        }
    }

    fun updateQuietHours(config: QuietHoursConfig) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(quietHours = config) }
            val prefs = preferencesDataStore.preferencesFlow.first()
            scheduler.scheduleSalawat(prefs.salawatSchedule, config)
            reschedulePrayers(prefs.prayerSettings)
        }
    }

    fun updatePrayerSettings(transform: (PrayerSettingsConfig) -> PrayerSettingsConfig) {
        viewModelScope.launch {
            var updated = preferences.value.prayerSettings
            preferencesDataStore.update { current ->
                updated = transform(current.prayerSettings)
                current.copy(prayerSettings = updated)
            }
            reschedulePrayers(updated)
        }
    }

    private fun reschedulePrayers(settings: PrayerSettingsConfig) {
        val city = IslamicCitiesCatalog.findById(settings.cityId).withCoordinatesOverride(
            settings.customLat,
            settings.customLng,
            settings.customLocationLabel
        )
        val today = LocalDate.now()
        val cached = if (settings.sourceMode == PrayerSourceMode.ONLINE) {
            OnlinePrayerSyncService.loadCached(appContext, city, today, settings.asrHanafi)
        } else {
            null
        }
        val daily = cached ?: PrayerTimesEngine.calculateDaily(
            city = city,
            date = today,
            asrHanafi = settings.asrHanafi
        )
        scheduler.scheduleDailyPrayers(daily, settings)
    }

    fun updateSalawatSchedule(transform: (SalawatScheduleConfig) -> SalawatScheduleConfig) {
        viewModelScope.launch {
            preferencesDataStore.update { current ->
                val next = transform(current.salawatSchedule)
                current.copy(
                    salawatSchedule = next,
                    salawatReminderEnabled = next.enabled,
                    salawatIntervalMinutes = next.intervalMinutes
                )
            }
            val prefs = preferencesDataStore.preferencesFlow.first()
            scheduler.scheduleSalawat(prefs.salawatSchedule, prefs.quietHours)
        }
    }

    fun testSalawatAudio() {
        val sched = preferences.value.salawatSchedule
        audioService.playSalawatWithFallback(
            customAudioUri = sched.customAudioUri,
            respectSilentMode = sched.respectSilentMode
        )
    }

    fun updateCustomAdhan(name: String?, uri: String?) {
        viewModelScope.launch {
            preferencesDataStore.update { current ->
                current.copy(
                    prayerSettings = current.prayerSettings.copy(
                        customAdhanName = name,
                        customAdhanUri = uri
                    )
                )
            }
        }
    }

    fun testPrayerAdhan() {
        val ps = preferences.value.prayerSettings
        audioService.playPrayerAdhanWithFallback(
            customAudioUri = ps.customAdhanUri,
            respectSilentMode = preferences.value.salawatSchedule.respectSilentMode
        )
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch { reminderRepository.deleteReminder(id) }
    }
}
