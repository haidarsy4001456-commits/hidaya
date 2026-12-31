package com.hidaya.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.hidaya.app.MainActivity
import com.hidaya.app.data.repository.StatsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles interactive notification action buttons for Salawat reminders:
 * «صليت عليه ﷺ» (+1 atomic Room log), «تأجيل 15 د», and «فتح هداية».
 */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var statsRepository: StatsRepository
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var audioService: TtsAudioService

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        val pendingResult = goAsync()

        when (intent.action) {
            ACTION_SALAWAT_DONE -> {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        statsRepository.recordIncrement(
                            dhikrId = SALAWAT_DHIKR_ID,
                            completedCycle = false
                        )
                        audioService.stopAll()
                        if (notifId != 0) {
                            NotificationManagerCompat.from(context).cancel(notifId)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SALAWAT_SNOOZE_15 -> {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        scheduler.scheduleSnooze15m()
                        audioService.stopAll()
                        if (notifId != 0) {
                            NotificationManagerCompat.from(context).cancel(notifId)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_OPEN_HIDAYA -> {
                try {
                    val launch = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(launch)
                    if (notifId != 0) {
                        NotificationManagerCompat.from(context).cancel(notifId)
                    }
                } finally {
                    pendingResult.finish()
                }
            }

            else -> pendingResult.finish()
        }
    }

    companion object {
        const val ACTION_SALAWAT_DONE = "com.hidaya.app.ACTION_SALAWAT_DONE"
        const val ACTION_SALAWAT_SNOOZE_15 = "com.hidaya.app.ACTION_SALAWAT_SNOOZE_15"
        const val ACTION_OPEN_HIDAYA = "com.hidaya.app.ACTION_OPEN_HIDAYA"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val SALAWAT_DHIKR_ID = "dhikr-salawat"
    }
}
