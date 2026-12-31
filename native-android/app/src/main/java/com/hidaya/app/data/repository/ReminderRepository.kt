package com.hidaya.app.data.repository

import com.hidaya.app.data.local.ReminderDao
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.di.IoDispatcher
import com.hidaya.app.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepository @Inject constructor(
    private val reminderDao: ReminderDao,
    private val scheduler: ReminderScheduler,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun observeReminders(): Flow<List<ReminderEntity>> = reminderDao.observeAll()

    suspend fun saveReminder(reminder: ReminderEntity) = withContext(ioDispatcher) {
        reminderDao.upsert(reminder)
        if (reminder.enabled) scheduler.schedule(reminder)
        else scheduler.cancel(reminder.id)
    }

    suspend fun deleteReminder(id: String) = withContext(ioDispatcher) {
        scheduler.cancel(id)
        reminderDao.deleteById(id)
    }

    suspend fun rescheduleAllEnabled() = withContext(ioDispatcher) {
        reminderDao.getAll().filter { it.enabled }.forEach { scheduler.schedule(it) }
    }
}
