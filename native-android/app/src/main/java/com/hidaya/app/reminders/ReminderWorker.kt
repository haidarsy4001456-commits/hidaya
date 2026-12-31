package com.hidaya.app.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hidaya.app.MainActivity
import com.hidaya.app.data.local.ReminderAlertMode
import com.hidaya.app.data.local.ReminderDao
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val preferencesDataStore: PreferencesDataStore,
    private val reminderDao: ReminderDao,
    private val scheduler: ReminderScheduler,
    private val ttsAudioService: TtsAudioService
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(ReminderScheduler.EXTRA_ID) ?: return Result.failure()
        val rawTitle = inputData.getString(ReminderScheduler.EXTRA_TITLE) ?: "تذكير هداية"
        val rawSpoken = inputData.getString(ReminderScheduler.EXTRA_SPOKEN) ?: rawTitle
        val timeHHMM = inputData.getString(ReminderScheduler.EXTRA_TIME) ?: "00:00"
        val isPrePrayer = id.startsWith(PRAYER_PRE_ID_PREFIX)
        val isExactPrayer = id.startsWith(PRAYER_ID_PREFIX) && !isPrePrayer
        val isAnyPrayer = isExactPrayer || isPrePrayer
        val isFridaySalawat = id == ReminderScheduler.FRIDAY_SALAWAT_REMINDER_ID
        val isSalawat = inputData.getBoolean(
            ReminderScheduler.EXTRA_IS_SALAWAT,
            id == ReminderScheduler.SALAWAT_REMINDER_ID || isFridaySalawat
        )
        val modeName = inputData.getString(ReminderScheduler.EXTRA_MODE) ?: ReminderAlertMode.CHIME.name
        val mode = runCatching { ReminderAlertMode.valueOf(modeName) }.getOrDefault(ReminderAlertMode.CHIME)

        val prefs = preferencesDataStore.preferencesFlow.first()
        if (isFridaySalawat && !prefs.fridaySalawatEnabled) {
            return Result.success()
        }
        val title = formatNumeral(rawTitle, prefs.numeralStyle)
        val spoken = formatNumeral(rawSpoken, prefs.numeralStyle)
        val body = if (isExactPrayer || isPrePrayer) {
            "$spoken (${formatNumeral(timeHHMM, prefs.numeralStyle)})"
        } else {
            spoken
        }

        val inQuietHours = prefs.quietHours.shouldSilence(timeHHMM, isPrayer = isAnyPrayer)
        val respectDnd = prefs.salawatSchedule.respectSilentMode
        val deviceSilent = respectDnd && ttsAudioService.isDeviceSilentOrDnd()
        val modeSilent = modeName == "SILENT" || mode == ReminderAlertMode.SILENT
        val shouldSilence = if (isFridaySalawat) {
            deviceSilent
        } else {
            inQuietHours || deviceSilent || modeSilent
        }

        val channelId = when {
            shouldSilence -> CHANNEL_SILENT_ID
            isFridaySalawat -> CHANNEL_FRIDAY_ID
            isAnyPrayer -> CHANNEL_PRAYER_ID
            isSalawat -> CHANNEL_SALAWAT_ID
            else -> CHANNEL_ATHKAR_ID
        }

        postNotification(
            notifId = id.hashCode(),
            channelId = channelId,
            title = title,
            body = body,
            isPrayer = isAnyPrayer,
            silent = shouldSilence,
            attachSalawatActions = isSalawat,
            openRoute = if (isFridaySalawat || isSalawat) "reminders" else null
        )

        if (!shouldSilence && prefs.soundEnabled) {
            when {
                isExactPrayer -> {
                    when (prefs.prayerSettings.prayerAlertMode) {
                        "CHIME" -> ttsAudioService.playSoftChime(respectSilentMode = respectDnd)
                        "SILENT" -> Unit
                        else -> ttsAudioService.playPrayerAdhanWithFallback(
                            customAudioUri = prefs.prayerSettings.customAdhanUri,
                            respectSilentMode = respectDnd
                        )
                    }
                }
                isPrePrayer || isFridaySalawat -> {
                    ttsAudioService.playSoftChime(respectSilentMode = respectDnd)
                }
                isSalawat -> {
                    ttsAudioService.playSalawatWithFallback(
                        customAudioUri = prefs.salawatSchedule.customAudioUri,
                        respectSilentMode = respectDnd,
                        fallbackText = rawSpoken
                    )
                }
                else -> {
                    when (mode) {
                        ReminderAlertMode.TTS -> ttsAudioService.speakArabic(rawSpoken, respectSilentMode = respectDnd)
                        ReminderAlertMode.CHIME -> ttsAudioService.playSoftChime(respectSilentMode = respectDnd)
                        ReminderAlertMode.SILENT -> Unit
                    }
                }
            }
        }

        // Reschedule next occurrence cleanly so outside-app notifications keep firing
        when {
            id == ReminderScheduler.FRIDAY_SALAWAT_REMINDER_ID -> {
                scheduler.scheduleFridaySalawat(prefs.fridaySalawatEnabled)
            }
            id == ReminderScheduler.SALAWAT_REMINDER_ID -> {
                scheduler.scheduleSalawat(prefs.salawatSchedule, prefs.quietHours)
            }
            isAnyPrayer -> {
                val baseCity = IslamicCitiesCatalog.findById(prefs.prayerSettings.cityId)
                val city = baseCity.withCoordinatesOverride(
                    prefs.prayerSettings.customLat,
                    prefs.prayerSettings.customLng,
                    prefs.prayerSettings.customLocationLabel
                )
                val today = LocalDate.now()
                val cachedOnline = if (prefs.prayerSettings.sourceMode == PrayerSourceMode.ONLINE) {
                    OnlinePrayerSyncService.loadCached(applicationContext, city, today, prefs.prayerSettings.asrHanafi)
                } else {
                    null
                }
                val daily = cachedOnline ?: PrayerTimesEngine.calculateDaily(
                    city = city,
                    date = today,
                    asrHanafi = prefs.prayerSettings.asrHanafi
                )
                scheduler.scheduleDailyPrayers(daily, prefs.prayerSettings)
            }
            id != ReminderScheduler.SALAWAT_SNOOZE_ID -> {
                reminderDao.getById(id)?.takeIf { it.enabled }?.let {
                    scheduler.schedule(it)
                }
            }
        }
        return Result.success()
    }

    private fun postNotification(
        notifId: Int,
        channelId: String,
        title: String,
        body: String,
        isPrayer: Boolean,
        silent: Boolean,
        attachSalawatActions: Boolean,
        openRoute: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notifCompat = NotificationManagerCompat.from(applicationContext)
        if (!notifCompat.areNotificationsEnabled()) {
            return
        }

        ensureChannels()

        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

        val openAppIntent = PendingIntent.getActivity(
            applicationContext,
            notifId,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (!openRoute.isNullOrBlank()) {
                    putExtra(MainActivity.EXTRA_OPEN_ROUTE, openRoute)
                }
            },
            pendingFlags
        )

        val priority = if (!silent && (isPrayer || attachSalawatActions)) {
            NotificationCompat.PRIORITY_HIGH
        } else if (silent) {
            NotificationCompat.PRIORITY_LOW
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setPriority(priority)
            .setCategory(if (isPrayer) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(silent)
            .setAutoCancel(true)

        if (!silent && Build.VERSION.SDK_INT < Build.VERSION_CODES.O && (isPrayer || attachSalawatActions)) {
            builder.setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
        }

        if (attachSalawatActions) {
            val doneIntent = PendingIntent.getBroadcast(
                applicationContext,
                notifId + 1,
                Intent(applicationContext, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_SALAWAT_DONE
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                },
                pendingFlags
            )
            val snoozeIntent = PendingIntent.getBroadcast(
                applicationContext,
                notifId + 2,
                Intent(applicationContext, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_SALAWAT_SNOOZE_15
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                },
                pendingFlags
            )
            val openIntent = PendingIntent.getBroadcast(
                applicationContext,
                notifId + 3,
                Intent(applicationContext, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_OPEN_HIDAYA
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                },
                pendingFlags
            )
            builder.addAction(0, "صليت عليه ﷺ", doneIntent)
            builder.addAction(0, "تأجيل 15 د", snoozeIntent)
            builder.addAction(0, "فتح هداية", openIntent)
        }

        try {
            notifCompat.notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently on Android 13+
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = applicationContext.getSystemService(NotificationManager::class.java) ?: return

        val prayerChannel = NotificationChannel(
            CHANNEL_PRAYER_ID,
            "مواقيت الصلاة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعارات دخول أوقات الصلاة خارج التطبيق"
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val salawatChannel = NotificationChannel(
            CHANNEL_SALAWAT_ID,
            "الصلاة على النبي ﷺ",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات دورية بالصلاة على النبي محمد ﷺ خارج التطبيق"
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val fridayChannel = NotificationChannel(
            CHANNEL_FRIDAY_ID,
            "تذكير يوم الجمعة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعار أسبوعي عند دخول يوم الجمعة للتذكير بالصلاة على النبي ﷺ"
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val athkarChannel = NotificationChannel(
            CHANNEL_ATHKAR_ID,
            "تذكيرات الأذكار",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكيرات أذكار الصباح والمساء والأذكار اليومية"
        }
        val silentChannel = NotificationChannel(
            CHANNEL_SILENT_ID,
            "تذكيرات صامتة",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "تنبيهات خلال ساعات الهدوء أو الوضع الصامت"
            setSound(null, null)
        }

        nm.createNotificationChannels(
            listOf(prayerChannel, salawatChannel, fridayChannel, athkarChannel, silentChannel)
        )
    }

    companion object {
        private const val PRAYER_ID_PREFIX = "prayer-"
        private const val PRAYER_PRE_ID_PREFIX = "prayer-pre-"
        private const val CHANNEL_PRAYER_ID = "hidaya_prayer_times"
        private const val CHANNEL_SALAWAT_ID = "hidaya_salawat_reminders"
        private const val CHANNEL_FRIDAY_ID = "hidaya_friday_salawat"
        private const val CHANNEL_ATHKAR_ID = "hidaya_athkar_reminders"
        private const val CHANNEL_SILENT_ID = "hidaya_silent_reminders"
        private const val TEST_NOTIFICATION_ID = 9901

        /** Posts an immediate test system notification outside the app UI; returns false if permission is missing. */
        fun postTestNotification(
            context: Context,
            title: String,
            body: String,
            isPrayer: Boolean = true
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                return false
            }
            val nm = context.getSystemService(NotificationManager::class.java) ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val prayerChannel = NotificationChannel(
                    CHANNEL_PRAYER_ID,
                    "مواقيت الصلاة",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات دخول أوقات الصلاة خارج التطبيق"
                    enableVibration(true)
                }
                val salawatChannel = NotificationChannel(
                    CHANNEL_SALAWAT_ID,
                    "الصلاة على النبي ﷺ",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات دورية بالصلاة على النبي محمد ﷺ خارج التطبيق"
                    enableVibration(true)
                }
                nm.createNotificationChannels(listOf(prayerChannel, salawatChannel))
            }
            val openAppIntent = PendingIntent.getActivity(
                context,
                TEST_NOTIFICATION_ID,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val channelId = if (isPrayer) CHANNEL_PRAYER_ID else CHANNEL_SALAWAT_ID
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(openAppIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(if (isPrayer) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .build()
            nm.notify(TEST_NOTIFICATION_ID, notification)
            return true
        }
    }
}

