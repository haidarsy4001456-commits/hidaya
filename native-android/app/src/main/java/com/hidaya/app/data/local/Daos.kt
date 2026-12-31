package com.hidaya.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class CategoryProgressSnapshot(
    val category: AthkarCategory,
    val totalItems: Int,
    val completedItems: Int,
    val totalTarget: Int,
    val completedCount: Int,
    val completionPercent: Int,
    val nextIncompleteDhikrId: String?
)

@Dao
interface AthkarDao {
    @Query("SELECT * FROM athkar ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM athkar WHERE category = :category ORDER BY sortOrder ASC, createdAt ASC")
    fun observeByCategory(category: AthkarCategory): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM athkar WHERE category = :category ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getByCategory(category: AthkarCategory): List<DhikrEntity>

    @Query("SELECT * FROM athkar ORDER BY sortOrder ASC")
    suspend fun getAll(): List<DhikrEntity>

    @Query("SELECT * FROM athkar WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DhikrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DhikrEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DhikrEntity>)

    @Query("DELETE FROM athkar WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM athkar")
    suspend fun clearAll()
}

@Dao
interface TasbihLogDao {
    @Query("SELECT * FROM tasbih_logs ORDER BY dateKey DESC")
    fun observeAll(): Flow<List<TasbihLogEntity>>

    @Query("SELECT * FROM tasbih_logs WHERE dateKey = :dateKey")
    fun observeByDate(dateKey: String): Flow<List<TasbihLogEntity>>

    @Query("SELECT * FROM tasbih_logs WHERE dateKey = :dateKey")
    suspend fun getByDate(dateKey: String): List<TasbihLogEntity>

    @Query("SELECT * FROM tasbih_logs")
    suspend fun getAll(): List<TasbihLogEntity>

    @Query("SELECT * FROM tasbih_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TasbihLogEntity?

    @Query("SELECT * FROM athkar WHERE category = :category ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAthkarForCategory(category: AthkarCategory): List<DhikrEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: TasbihLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<TasbihLogEntity>)

    @Query("DELETE FROM tasbih_logs")
    suspend fun clearAll()

    /**
     * Atomic read-modify-write for incrementing a dhikr counter and cycle completion.
     */
    @Transaction
    suspend fun recordDhikrTapAtomic(
        dhikrId: String,
        dateKey: String,
        completedCycle: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): TasbihLogEntity {
        val logId = "${dhikrId}_${dateKey}"
        val existing = getById(logId)
        val updated = TasbihLogEntity(
            id = logId,
            dhikrId = dhikrId,
            dateKey = dateKey,
            count = (existing?.count ?: 0) + 1,
            completedCycles = (existing?.completedCycles ?: 0) + if (completedCycle) 1 else 0,
            updatedAt = nowMillis
        )
        upsert(updated)
        return updated
    }

    /**
     * Atomic read-modify-write for undoing a dhikr tap without dropping below zero.
     */
    @Transaction
    suspend fun recordDhikrUndoAtomic(
        dhikrId: String,
        dateKey: String,
        undoCycle: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): TasbihLogEntity? {
        val logId = "${dhikrId}_${dateKey}"
        val existing = getById(logId) ?: return null
        if (existing.count <= 0) return existing
        val updated = existing.copy(
            count = (existing.count - 1).coerceAtLeast(0),
            completedCycles = (existing.completedCycles - if (undoCycle) 1 else 0).coerceAtLeast(0),
            updatedAt = nowMillis
        )
        upsert(updated)
        return updated
    }

    /**
     * Computes an independent, transactionally consistent completion snapshot for
     * Morning or Evening athkar on a given dateKey.
     */
    @Transaction
    suspend fun getCategoryProgressSnapshot(
        category: AthkarCategory,
        dateKey: String
    ): CategoryProgressSnapshot {
        val items = getAthkarForCategory(category)
        val dayLogs = getByDate(dateKey).associateBy { it.dhikrId }
        var totalTarget = 0
        var completedCount = 0
        var completedItems = 0
        var nextIncompleteId: String? = null

        for (item in items) {
            val target = item.targetCount.coerceAtLeast(1)
            val logged = (dayLogs[item.id]?.count ?: 0).coerceAtLeast(0)
            totalTarget += target
            completedCount += logged.coerceAtMost(target)
            if (logged >= target) {
                completedItems++
            } else if (nextIncompleteId == null) {
                nextIncompleteId = item.id
            }
        }

        val percent = if (totalTarget > 0) {
            ((completedCount * 100f) / totalTarget).toInt().coerceIn(0, 100)
        } else 0

        return CategoryProgressSnapshot(
            category = category,
            totalItems = items.size,
            completedItems = completedItems,
            totalTarget = totalTarget,
            completedCount = completedCount,
            completionPercent = percent,
            nextIncompleteDhikrId = nextIncompleteId ?: items.firstOrNull()?.id
        )
    }
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY timeHHMM ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reminders: List<ReminderEntity>)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM reminders")
    suspend fun clearAll()
}
