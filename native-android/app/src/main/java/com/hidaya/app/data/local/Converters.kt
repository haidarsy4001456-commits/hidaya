package com.hidaya.app.data.local

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromCategory(value: AthkarCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): AthkarCategory =
        runCatching { AthkarCategory.valueOf(value) }.getOrDefault(AthkarCategory.GENERAL)

    @TypeConverter
    fun fromAlertMode(value: ReminderAlertMode): String = value.name

    @TypeConverter
    fun toAlertMode(value: String): ReminderAlertMode =
        runCatching { ReminderAlertMode.valueOf(value) }.getOrDefault(ReminderAlertMode.CHIME)

    @TypeConverter
    fun fromIntList(value: List<Int>): String = value.distinct().sorted().joinToString(",")

    @TypeConverter
    fun toIntList(value: String): List<Int> =
        if (value.isBlank()) emptyList()
        else value.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 0..6 }
}
