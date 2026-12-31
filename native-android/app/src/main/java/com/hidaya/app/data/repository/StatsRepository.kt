package com.hidaya.app.data.repository

import com.hidaya.app.data.local.AthkarCategory
import com.hidaya.app.data.local.CategoryProgressSnapshot
import com.hidaya.app.data.local.TasbihLogDao
import com.hidaya.app.data.local.TasbihLogEntity
import com.hidaya.app.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatsRepository @Inject constructor(
    private val logDao: TasbihLogDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun observeLogs(): Flow<List<TasbihLogEntity>> = logDao.observeAll()

    fun observeTodayLogs(): Flow<List<TasbihLogEntity>> =
        logDao.observeByDate(LocalDate.now().toString())

    suspend fun recordIncrement(dhikrId: String, completedCycle: Boolean) =
        withContext(ioDispatcher) {
            logDao.recordDhikrTapAtomic(
                dhikrId = dhikrId,
                dateKey = LocalDate.now().toString(),
                completedCycle = completedCycle
            )
        }

    suspend fun recordDecrement(dhikrId: String, undoCycle: Boolean) =
        withContext(ioDispatcher) {
            logDao.recordDhikrUndoAtomic(
                dhikrId = dhikrId,
                dateKey = LocalDate.now().toString(),
                undoCycle = undoCycle
            )
        }

    suspend fun getCategoryProgress(
        category: AthkarCategory,
        dateKey: String = LocalDate.now().toString()
    ): CategoryProgressSnapshot = withContext(ioDispatcher) {
        logDao.getCategoryProgressSnapshot(category, dateKey)
    }
}
