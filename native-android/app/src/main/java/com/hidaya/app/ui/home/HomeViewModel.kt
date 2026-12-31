package com.hidaya.app.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hidaya.app.data.local.AthkarCategory
import com.hidaya.app.data.local.CategoryProgressSnapshot
import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.data.local.TasbihLogEntity
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.CounterDisplayMode
import com.hidaya.app.data.prefs.PrayerSettingsConfig
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.repository.AthkarRepository
import com.hidaya.app.data.repository.StatsRepository
import com.hidaya.app.domain.prayer.DailyPrayerTimes
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerSyncStatus
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import com.hidaya.app.domain.wird.QuranSurahsCatalog
import com.hidaya.app.reminders.ReminderScheduler
import com.hidaya.app.reminders.TtsAudioService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HomeStatsUi(
    val todayCount: Int = 0,
    val totalCycles: Int = 0,
    val currentStreak: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val athkarRepository: AthkarRepository,
    private val statsRepository: StatsRepository,
    private val preferencesDataStore: PreferencesDataStore,
    private val reminderScheduler: ReminderScheduler,
    private val ttsAudioService: TtsAudioService
) : ViewModel() {

    private val _onlineDailyPrayers = MutableStateFlow<DailyPrayerTimes?>(null)
    val onlineDailyPrayers: StateFlow<DailyPrayerTimes?> = _onlineDailyPrayers.asStateFlow()

    private val _prayerSyncStatus = MutableStateFlow(PrayerSyncStatus.IDLE)
    val prayerSyncStatus: StateFlow<PrayerSyncStatus> = _prayerSyncStatus.asStateFlow()

    val preferences: StateFlow<AppPreferences> = preferencesDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    val allAthkar: StateFlow<List<DhikrEntity>> = athkarRepository.observeAthkar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeDhikr: StateFlow<DhikrEntity?> = combine(
        allAthkar,
        preferences
    ) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeDhikrId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val allLogs = statsRepository.observeLogs()
    private val todayLogs = statsRepository.observeTodayLogs()

    val stats: StateFlow<HomeStatsUi> = allLogs.map { logs ->
        computeHomeStats(logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeStatsUi())

    val salawatTotalCount: StateFlow<Int> = allLogs.map { logs ->
        logs.filter { it.dhikrId == SALAWAT_DHIKR_ID }.sumOf { it.count }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val morningProgress: StateFlow<CategoryProgressSnapshot> = combine(
        allAthkar,
        todayLogs
    ) { _, _ ->
        statsRepository.getCategoryProgress(AthkarCategory.MORNING, LocalDate.now().toString())
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CategoryProgressSnapshot(AthkarCategory.MORNING, 0, 0, 0, 0, 0, null)
    )

    val eveningProgress: StateFlow<CategoryProgressSnapshot> = combine(
        allAthkar,
        todayLogs
    ) { _, _ ->
        statsRepository.getCategoryProgress(AthkarCategory.EVENING, LocalDate.now().toString())
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CategoryProgressSnapshot(AthkarCategory.EVENING, 0, 0, 0, 0, 0, null)
    )

    fun incrementCounter() {
        viewModelScope.launch {
            val prefs = preferences.value
            val current = activeDhikr.value
            val dhikrId = current?.id ?: prefs.activeDhikrId
            val target = (current?.targetCount ?: 100).coerceAtLeast(1)
            val nextCount = prefs.sessionCount + 1
            val completedCycle = nextCount % target == 0

            statsRepository.recordIncrement(dhikrId = dhikrId, completedCycle = completedCycle)

            val shouldAdvance = completedCycle && prefs.autoAdvanceWird && current != null &&
                (current.category == AthkarCategory.MORNING || current.category == AthkarCategory.EVENING)

            if (shouldAdvance && current != null) {
                val sameCategory = allAthkar.value
                    .filter { it.category == current.category }
                    .sortedBy { it.sortOrder }
                val idx = sameCategory.indexOfFirst { it.id == current.id }
                val nextItem = if (idx in 0 until sameCategory.lastIndex) sameCategory[idx + 1] else null
                if (nextItem != null) {
                    preferencesDataStore.update {
                        it.copy(activeDhikrId = nextItem.id, sessionCount = 0)
                    }
                    return@launch
                }
            }

            preferencesDataStore.update { it.copy(activeDhikrId = dhikrId, sessionCount = nextCount) }
        }
    }

    fun decrementCounter() {
        viewModelScope.launch {
            val prefs = preferences.value
            if (prefs.sessionCount <= 0) return@launch
            val current = activeDhikr.value
            val target = (current?.targetCount ?: 100).coerceAtLeast(1)
            val wasCycleComplete = prefs.sessionCount % target == 0
            preferencesDataStore.update {
                it.copy(sessionCount = (it.sessionCount - 1).coerceAtLeast(0))
            }
            statsRepository.recordDecrement(current?.id ?: prefs.activeDhikrId, wasCycleComplete)
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(sessionCount = 0) }
        }
    }

    fun selectDhikr(dhikrId: String) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(activeDhikrId = dhikrId, sessionCount = 0) }
        }
    }

    fun nextDhikr() {
        val list = allAthkar.value
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == preferences.value.activeDhikrId }
        val nextItem = list[(currentIdx + 1) % list.size]
        selectDhikr(nextItem.id)
    }

    fun updateActiveTarget(targetCount: Int) {
        val current = activeDhikr.value ?: return
        val clamped = targetCount.coerceIn(1, 10_000)
        viewModelScope.launch {
            athkarRepository.upsertDhikr(current.copy(targetCount = clamped))
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(soundEnabled = !it.soundEnabled) }
        }
    }

    fun startWird(snapshot: CategoryProgressSnapshot, onStarted: () -> Unit) {
        val targetId = snapshot.nextIncompleteDhikrId ?: return
        viewModelScope.launch {
            preferencesDataStore.update {
                it.copy(activeDhikrId = targetId, sessionCount = 0)
            }
            onStarted()
        }
    }

    fun recordSalawat() {
        viewModelScope.launch {
            statsRepository.recordIncrement(dhikrId = SALAWAT_DHIKR_ID, completedCycle = false)
            preferencesDataStore.update { prefs ->
                if (prefs.activeDhikrId == SALAWAT_DHIKR_ID) {
                    prefs.copy(sessionCount = prefs.sessionCount + 1)
                } else {
                    prefs
                }
            }
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            preferencesDataStore.update { prefs ->
                val next = if (prefs.themeMode == AppThemeMode.DARK_EMERALD) {
                    AppThemeMode.IVORY_LIGHT
                } else {
                    AppThemeMode.DARK_EMERALD
                }
                prefs.copy(themeMode = next)
            }
        }
    }

    fun updateDailyWird(surahNumber: Int, currentAyah: Int) {
        val snap = QuranSurahsCatalog.computeProgress(surahNumber, currentAyah)
        viewModelScope.launch {
            preferencesDataStore.update { prefs ->
                prefs.copy(
                    prayerSettings = prefs.prayerSettings.copy(
                        dailyWirdSurahNumber = snap.surah.number,
                        dailyWirdSurahName = snap.surah.nameAr,
                        dailyWirdCurrentAyah = snap.currentAyah,
                        dailyWirdTotalAyahs = snap.surah.totalAyahs,
                        dailyWirdPercent = snap.percent,
                        dailyWirdLabel = snap.label
                    )
                )
            }
        }
    }

    fun useCustomLocation(lat: Double, lng: Double, label: String = "موقعي الحالي") {
        updatePrayerSettings {
            it.copy(
                customLat = lat,
                customLng = lng,
                customLocationLabel = label,
                sourceMode = PrayerSourceMode.ONLINE
            )
        }
    }

    fun testPrayerAdhan() {
        val ps = preferences.value.prayerSettings
        ttsAudioService.playPrayerAdhanWithFallback(
            customAudioUri = ps.customAdhanUri,
            respectSilentMode = preferences.value.salawatSchedule.respectSilentMode
        )
    }

    fun updatePrayerSettings(transform: (PrayerSettingsConfig) -> PrayerSettingsConfig) {
        viewModelScope.launch {
            var updatedSettings = preferences.value.prayerSettings
            preferencesDataStore.update { prefs ->
                updatedSettings = transform(prefs.prayerSettings)
                prefs.copy(prayerSettings = updatedSettings)
            }
            val city = IslamicCitiesCatalog.findById(updatedSettings.cityId)
                .withCoordinatesOverride(
                    updatedSettings.customLat,
                    updatedSettings.customLng,
                    updatedSettings.customLocationLabel
                )
            val today = LocalDate.now()
            val offlineDaily = PrayerTimesEngine.calculateDaily(
                city = city,
                date = today,
                asrHanafi = updatedSettings.asrHanafi
            )
            if (updatedSettings.sourceMode == PrayerSourceMode.ONLINE) {
                val cached = OnlinePrayerSyncService.loadCached(appContext, city, today, updatedSettings.asrHanafi)
                _onlineDailyPrayers.value = cached
                reminderScheduler.scheduleDailyPrayers(cached ?: offlineDaily, updatedSettings)
                syncPrayerTimesNow()
            } else {
                _onlineDailyPrayers.value = null
                _prayerSyncStatus.value = PrayerSyncStatus.IDLE
                reminderScheduler.scheduleDailyPrayers(offlineDaily, updatedSettings)
            }
        }
    }

    fun setPrayerSourceMode(mode: PrayerSourceMode) {
        updatePrayerSettings { it.copy(sourceMode = mode) }
    }

    fun syncPrayerTimesNow() {
        viewModelScope.launch {
            val ps = preferences.value.prayerSettings
            val city = IslamicCitiesCatalog.findById(ps.cityId)
                .withCoordinatesOverride(ps.customLat, ps.customLng, ps.customLocationLabel)
            val today = LocalDate.now()
            val cached = OnlinePrayerSyncService.loadCached(appContext, city, today, ps.asrHanafi)
            if (cached != null) {
                _onlineDailyPrayers.value = cached
            }
            _prayerSyncStatus.value = PrayerSyncStatus.SYNCING
            val fetched = OnlinePrayerSyncService.fetchAndCache(appContext, city, today, ps.asrHanafi)
            if (fetched != null) {
                _onlineDailyPrayers.value = fetched
                _prayerSyncStatus.value = PrayerSyncStatus.SYNCED
                preferencesDataStore.update { prefs ->
                    prefs.copy(
                        prayerSettings = prefs.prayerSettings.copy(
                            sourceMode = PrayerSourceMode.ONLINE,
                            lastSyncedAt = System.currentTimeMillis()
                        )
                    )
                }
                reminderScheduler.scheduleDailyPrayers(fetched, preferences.value.prayerSettings)
            } else {
                _prayerSyncStatus.value = PrayerSyncStatus.OFFLINE_FALLBACK
            }
        }
    }

    fun openMechanicalRing(onOpen: () -> Unit) {
        viewModelScope.launch {
            preferencesDataStore.update {
                it.copy(counterDisplayMode = CounterDisplayMode.MECHANICAL)
            }
            onOpen()
        }
    }

    private fun computeHomeStats(logs: List<TasbihLogEntity>): HomeStatsUi {
        val today = LocalDate.now()
        val dailyTotals = logs.groupBy { it.dateKey }.mapValues { entry -> entry.value.sumOf { it.count } }
        val todayCount = dailyTotals[today.toString()] ?: 0
        val totalCycles = logs.sumOf { it.completedCycles }

        var cursor = if (todayCount > 0) today else today.minusDays(1)
        var streak = 0
        while ((dailyTotals[cursor.toString()] ?: 0) > 0) {
            streak++
            cursor = cursor.minusDays(1)
        }

        return HomeStatsUi(
            todayCount = todayCount,
            totalCycles = totalCycles,
            currentStreak = streak
        )
    }

    companion object {
        const val SALAWAT_DHIKR_ID = "dhikr-salawat"
    }
}
