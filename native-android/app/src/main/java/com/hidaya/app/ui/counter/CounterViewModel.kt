package com.hidaya.app.ui.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hidaya.app.data.local.AthkarCategory
import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.BeadMaterial
import com.hidaya.app.data.prefs.CounterDisplayMode
import com.hidaya.app.data.prefs.HapticStrength
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.repository.AthkarRepository
import com.hidaya.app.data.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CounterViewModel @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
    private val athkarRepository: AthkarRepository,
    private val statsRepository: StatsRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    private val allAthkar: StateFlow<List<DhikrEntity>> = athkarRepository.observeAthkar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeDhikr: StateFlow<DhikrEntity?> = combine(
        allAthkar,
        preferences
    ) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeDhikrId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun increment() {
        viewModelScope.launch {
            val prefs = preferences.value
            val current = activeDhikr.value
            val target = (current?.targetCount ?: 33).coerceAtLeast(1)
            val nextCount = prefs.sessionCount + 1
            val completedCycle = nextCount % target == 0

            // Atomic Room update
            statsRepository.recordIncrement(prefs.activeDhikrId, completedCycle)

            // Auto-advance inside Morning/Evening wird upon completing target
            val shouldAdvance = completedCycle && prefs.autoAdvanceWird && current != null &&
                (current.category == AthkarCategory.MORNING || current.category == AthkarCategory.EVENING)

            if (shouldAdvance && current != null) {
                val sameCategory = allAthkar.value
                    .filter { it.category == current.category }
                    .sortedBy { it.sortOrder }
                val idx = sameCategory.indexOfFirst { it.id == current.id }
                val nextDhikr = if (idx in 0 until sameCategory.lastIndex) sameCategory[idx + 1] else null
                if (nextDhikr != null) {
                    preferencesDataStore.update {
                        it.copy(activeDhikrId = nextDhikr.id, sessionCount = 0)
                    }
                    return@launch
                }
            }

            preferencesDataStore.update { it.copy(sessionCount = nextCount) }
        }
    }

    fun decrement() {
        viewModelScope.launch {
            val prefs = preferences.value
            if (prefs.sessionCount <= 0) return@launch
            val target = (activeDhikr.value?.targetCount ?: 33).coerceAtLeast(1)
            val wasCycleComplete = prefs.sessionCount % target == 0
            preferencesDataStore.update { it.copy(sessionCount = (it.sessionCount - 1).coerceAtLeast(0)) }
            statsRepository.recordDecrement(prefs.activeDhikrId, wasCycleComplete)
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(sessionCount = 0) }
        }
    }

    fun setDisplayMode(mode: CounterDisplayMode) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(counterDisplayMode = mode) }
        }
    }

    fun setBeadMaterial(material: BeadMaterial) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(beadMaterial = material) }
        }
    }

    fun setHapticStrength(strength: HapticStrength) {
        viewModelScope.launch {
            preferencesDataStore.update {
                it.copy(hapticStrength = strength, hapticEnabled = strength != HapticStrength.OFF)
            }
        }
    }

    fun setAutoAdvanceWird(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(autoAdvanceWird = enabled) }
        }
    }
}
