package com.hidaya.app.ui.athkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hidaya.app.data.local.AthkarCategory
import com.hidaya.app.data.local.CategoryProgressSnapshot
import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.repository.AthkarRepository
import com.hidaya.app.data.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AthkarViewModel @Inject constructor(
    private val athkarRepository: AthkarRepository,
    private val statsRepository: StatsRepository,
    private val preferencesDataStore: PreferencesDataStore
) : ViewModel() {

    val athkar: StateFlow<List<DhikrEntity>> = athkarRepository.observeAthkar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val numeralStyle: StateFlow<NumeralStyle> = preferencesDataStore.preferencesFlow
        .map { it.numeralStyle }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NumeralStyle.WESTERN)

    val morningProgress: StateFlow<CategoryProgressSnapshot> = combine(
        athkar,
        statsRepository.observeTodayLogs()
    ) { _, _ ->
        statsRepository.getCategoryProgress(AthkarCategory.MORNING, LocalDate.now().toString())
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CategoryProgressSnapshot(AthkarCategory.MORNING, 0, 0, 0, 0, 0, null)
    )

    val eveningProgress: StateFlow<CategoryProgressSnapshot> = combine(
        athkar,
        statsRepository.observeTodayLogs()
    ) { _, _ ->
        statsRepository.getCategoryProgress(AthkarCategory.EVENING, LocalDate.now().toString())
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CategoryProgressSnapshot(AthkarCategory.EVENING, 0, 0, 0, 0, 0, null)
    )

    fun toggleFavorite(entity: DhikrEntity) {
        viewModelScope.launch { athkarRepository.toggleFavorite(entity) }
    }

    fun selectForCounter(entity: DhikrEntity) {
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(activeDhikrId = entity.id, sessionCount = 0) }
        }
    }

    fun continueWird(snapshot: CategoryProgressSnapshot) {
        val targetId = snapshot.nextIncompleteDhikrId ?: return
        viewModelScope.launch {
            preferencesDataStore.update { it.copy(activeDhikrId = targetId, sessionCount = 0) }
        }
    }

    fun addCustom(text: String, source: String, category: AthkarCategory, targetCount: Int) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || targetCount !in 1..10000) return
        viewModelScope.launch {
            athkarRepository.upsertDhikr(
                DhikrEntity(
                    id = "custom-${UUID.randomUUID()}",
                    text = cleanText,
                    source = source.ifBlank { "ذكر مخصص" },
                    category = category,
                    targetCount = targetCount,
                    isFavorite = true,
                    isCustom = true
                )
            )
        }
    }

    fun deleteCustom(id: String) {
        viewModelScope.launch { athkarRepository.deleteDhikr(id) }
    }
}
