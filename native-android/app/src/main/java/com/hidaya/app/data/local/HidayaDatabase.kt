package com.hidaya.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        DhikrEntity::class,
        TasbihLogEntity::class,
        ReminderEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class HidayaDatabase : RoomDatabase() {
    abstract fun athkarDao(): AthkarDao
    abstract fun tasbihLogDao(): TasbihLogDao
    abstract fun reminderDao(): ReminderDao
}
