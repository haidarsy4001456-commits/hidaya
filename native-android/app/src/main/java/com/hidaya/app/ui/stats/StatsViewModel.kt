package com.hidaya.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hidaya.app.data.local.TasbihLogEntity
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class StatsUiState(
    val todayCount: Int = 0,
    val totalCount: Int = 0,
    val totalCycles: Int = 0,
    val currentStreak: Int = 0,
    val numeralStyle: NumeralStyle = NumeralStyle.WESTERN
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    statsRepository: StatsRepository,
    preferencesDataStore: PreferencesDataStore
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        statsRepository.observeLogs(),
        preferencesDataStore.preferencesFlow
    ) { logs, prefs ->
        computeStats(logs).copy(numeralStyle = prefs.numeralStyle)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    private fun computeStats(logs: List<TasbihLogEntity>): StatsUiState {
        val today = LocalDate.now()
        val dailyTotals = logs.groupBy { it.dateKey }.mapValues { entry -> entry.value.sumOf { it.count } }
        val todayCount = dailyTotals[today.toString()] ?: 0
        val totalCount = logs.sumOf { it.count }
        val totalCycles = logs.sumOf { it.completedCycles }

        var cursor = if (todayCount > 0) today else today.minusDays(1)
        var streak = 0
        while ((dailyTotals[cursor.toString()] ?: 0) > 0) {
            streak++
            cursor = cursor.minusDays(1)
        }

        return StatsUiState(
            todayCount = todayCount,
            totalCount = totalCount,
            totalCycles = totalCycles,
            currentStreak = streak
        )
    }
}
