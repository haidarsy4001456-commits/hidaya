package com.hidaya.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val data = Data.Builder()
            .putString(ReminderScheduler.EXTRA_ID, intent.getStringExtra(ReminderScheduler.EXTRA_ID))
            .putString(ReminderScheduler.EXTRA_TITLE, intent.getStringExtra(ReminderScheduler.EXTRA_TITLE))
            .putString(ReminderScheduler.EXTRA_SPOKEN, intent.getStringExtra(ReminderScheduler.EXTRA_SPOKEN))
            .putString(ReminderScheduler.EXTRA_TIME, intent.getStringExtra(ReminderScheduler.EXTRA_TIME))
            .putString(ReminderScheduler.EXTRA_MODE, intent.getStringExtra(ReminderScheduler.EXTRA_MODE))
            .putBoolean(
                ReminderScheduler.EXTRA_IS_SALAWAT,
                intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_SALAWAT, false)
            )
            .build()

        val work = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(data)
            .build()
        WorkManager.getInstance(context).enqueue(work)
    }
}
