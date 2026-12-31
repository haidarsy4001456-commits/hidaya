package com.hidaya.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AthkarCategory {
    MORNING, EVENING, AFTER_PRAYER, SLEEP, WAKEUP, GENERAL
}

enum class ReminderAlertMode {
    SILENT, CHIME, TTS
}

@Entity(tableName = "athkar")
data class DhikrEntity(
    @PrimaryKey val id: String,
    val text: String,
    val virtue: String? = null,
    val source: String,
    val grade: String? = null,
    val category: AthkarCategory,
    val targetCount: Int,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasbih_logs")
data class TasbihLogEntity(
    @PrimaryKey val id: String, // "${dhikrId}_${dateKey}"
    val dhikrId: String,
    val dateKey: String, // YYYY-MM-DD
    val count: Int,
    val completedCycles: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val spokenText: String,
    val timeHHMM: String,
    val daysOfWeek: List<Int>, // 0=Sun..6=Sat
    val enabled: Boolean,
    val alertMode: ReminderAlertMode,
    val lastTriggeredDateKey: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
