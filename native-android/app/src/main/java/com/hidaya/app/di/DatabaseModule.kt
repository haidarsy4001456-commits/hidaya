package com.hidaya.app.di

import android.content.Context
import androidx.room.Room
import com.hidaya.app.data.local.AthkarDao
import com.hidaya.app.data.local.HidayaDatabase
import com.hidaya.app.data.local.ReminderDao
import com.hidaya.app.data.local.TasbihLogDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HidayaDatabase =
        Room.databaseBuilder(
            context,
            HidayaDatabase::class.java,
            "hidaya_room_db_v2"
        )
            .fallbackToDestructiveMigration(false)
            .build()

    @Provides
    fun provideAthkarDao(db: HidayaDatabase): AthkarDao = db.athkarDao()

    @Provides
    fun provideTasbihLogDao(db: HidayaDatabase): TasbihLogDao = db.tasbihLogDao()

    @Provides
    fun provideReminderDao(db: HidayaDatabase): ReminderDao = db.reminderDao()
}
