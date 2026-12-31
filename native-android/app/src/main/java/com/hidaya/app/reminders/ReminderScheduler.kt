package com.hidaya.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.hidaya.app.data.local.ReminderAlertMode
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.data.prefs.PrayerSettingsConfig
import com.hidaya.app.data.prefs.QuietHoursConfig
import com.hidaya.app.data.prefs.SalawatScheduleConfig
import com.hidaya.app.data.prefs.SalawatScheduleMode
import com.hidaya.app.domain.prayer.DailyPrayerTimes
import com.hidaya.app.domain.prayer.PrayerKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager? = context.getSystemService(AlarmManager::class.java)

    fun schedule(reminder: ReminderEntity) {
        val parts = reminder.timeHHMM.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleExactAt(
            requestId = reminder.id,
            triggerAtMillis = cal.timeInMillis,
            title = reminder.title,
            spoken = reminder.spokenText,
            timeHHMM = reminder.timeHHMM,
            mode = reminder.alertMode.name,
            isSalawat = reminder.id == SALAWAT_REMINDER_ID
        )
    }

    /**
     * Schedules the next Salawat "كل وقت بوقته" alarm according to the active mode:
     * INTERVAL (5..240m), FIXED_TIMES (HH:mm list), or SMART_RANDOM (min..max).
     */
    fun scheduleSalawat(config: SalawatScheduleConfig, quietHours: QuietHoursConfig) {
        cancel(SALAWAT_REMINDER_ID)
        if (!config.enabled) return

        val nextCal = when (config.mode) {
            SalawatScheduleMode.INTERVAL -> {
                val mins = config.intervalMinutes.coerceAtLeast(5)
                Calendar.getInstance().apply { add(Calendar.MINUTE, mins) }
            }
            SalawatScheduleMode.SMART_RANDOM -> {
                val minM = config.randomMinMinutes.coerceAtLeast(5)
                val maxM = config.randomMaxMinutes.coerceAtLeast(minM + 5)
                val chosen = Random.nextInt(minM, maxM + 1)
                Calendar.getInstance().apply { add(Calendar.MINUTE, chosen) }
            }
            SalawatScheduleMode.FIXED_TIMES -> {
                findNextFixedOccurrence(config.fixedTimes)
            }
        } ?: return

        val hhmm = String.format(
            Locale.US,
            "%02d:%02d",
            nextCal.get(Calendar.HOUR_OF_DAY),
            nextCal.get(Calendar.MINUTE)
        )

        // Advance past quiet hours if enabled for interval / random modes
        if (quietHours.enabled && quietHours.contains(hhmm) && config.mode != SalawatScheduleMode.FIXED_TIMES) {
            val endParts = quietHours.endHHMM.split(":")
            val endH = endParts.getOrNull(0)?.toIntOrNull() ?: 5
            val endM = endParts.getOrNull(1)?.toIntOrNull() ?: 0
            nextCal.set(Calendar.HOUR_OF_DAY, endH)
            nextCal.set(Calendar.MINUTE, endM)
            nextCal.set(Calendar.SECOND, 0)
            if (nextCal.timeInMillis <= System.currentTimeMillis()) {
                nextCal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val finalHHMM = String.format(
            Locale.US,
            "%02d:%02d",
            nextCal.get(Calendar.HOUR_OF_DAY),
            nextCal.get(Calendar.MINUTE)
        )

        scheduleExactAt(
            requestId = SALAWAT_REMINDER_ID,
            triggerAtMillis = nextCal.timeInMillis,
            title = "تذكير الصلاة على النبي ﷺ",
            spoken = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            timeHHMM = finalHHMM,
            mode = ReminderAlertMode.TTS.name,
            isSalawat = true
        )
    }

    fun scheduleSnooze15m() {
        val trigger = Calendar.getInstance().apply { add(Calendar.MINUTE, 15) }
        val hhmm = String.format(
            Locale.US,
            "%02d:%02d",
            trigger.get(Calendar.HOUR_OF_DAY),
            trigger.get(Calendar.MINUTE)
        )
        scheduleExactAt(
            requestId = SALAWAT_SNOOZE_ID,
            triggerAtMillis = trigger.timeInMillis,
            title = "تذكير الصلاة على النبي ﷺ",
            spoken = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            timeHHMM = hhmm,
            mode = ReminderAlertMode.TTS.name,
            isSalawat = true
        )
    }

    /**
     * Schedules a weekly heads-up reminder right at the entry of Friday (00:00 local time)
     * in a locale-independent way regardless of the device's firstDayOfWeek setting.
     */
    fun scheduleFridaySalawat(enabled: Boolean) {
        cancel(FRIDAY_SALAWAT_REMINDER_ID)
        if (!enabled) return

        val now = Calendar.getInstance()
        val nowMs = now.timeInMillis
        val cal = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val daysUntilFriday = (Calendar.FRIDAY - get(Calendar.DAY_OF_WEEK) + 7) % 7
            add(Calendar.DAY_OF_YEAR, daysUntilFriday)
            if (timeInMillis <= nowMs) {
                add(Calendar.DAY_OF_YEAR, 7)
            }
        }

        scheduleExactAt(
            requestId = FRIDAY_SALAWAT_REMINDER_ID,
            triggerAtMillis = cal.timeInMillis,
            title = "جمعة مباركة",
            spoken = "اللهم صلِّ وسلم على نبينا محمد — لا تنسَ الإكثار من الصلاة على النبي ﷺ اليوم",
            timeHHMM = "00:00",
            mode = ReminderAlertMode.CHIME.name,
            isSalawat = true
        )
    }

    fun scheduleDailyPrayers(daily: DailyPrayerTimes, settings: PrayerSettingsConfig) {
        cancelDailyPrayers()
        if (!settings.alertsEnabled) return

        val nowMs = System.currentTimeMillis()
        val preOffset = settings.preAlertMinutes.coerceIn(0, 60)
        val exactMode = settings.prayerAlertMode.takeIf { it in PrayerSettingsConfig.ALLOWED_ALERT_MODES } ?: "ADHAN"
        val preMode = if (exactMode == "SILENT") ReminderAlertMode.SILENT.name else ReminderAlertMode.CHIME.name

        for (prayer in daily.prayers) {
            val enabled = when (prayer.key) {
                PrayerKey.FAJR -> settings.fajrAlert
                PrayerKey.DHUHR -> settings.dhuhrAlert
                PrayerKey.ASR -> settings.asrAlert
                PrayerKey.MAGHRIB -> settings.maghribAlert
                PrayerKey.ISHA -> settings.ishaAlert
            }
            if (!enabled) continue

            val parts = prayer.time24.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: continue
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: continue
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMs) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val keyLower = prayer.key.name.lowercase(Locale.US)
            scheduleExactAt(
                requestId = "prayer-$keyLower",
                triggerAtMillis = cal.timeInMillis,
                title = "حان وقت صلاة ${prayer.labelAr}",
                spoken = "حان الآن موعد أذان صلاة ${prayer.labelAr} في ${daily.city.nameAr}",
                timeHHMM = prayer.time24,
                mode = exactMode,
                isSalawat = false
            )

            if (preOffset > 0) {
                val preCal = (cal.clone() as Calendar).apply {
                    add(Calendar.MINUTE, -preOffset)
                    if (timeInMillis <= nowMs) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                val preHHMM = String.format(
                    Locale.US,
                    "%02d:%02d",
                    preCal.get(Calendar.HOUR_OF_DAY),
                    preCal.get(Calendar.MINUTE)
                )
                scheduleExactAt(
                    requestId = "prayer-pre-$keyLower",
                    triggerAtMillis = preCal.timeInMillis,
                    title = "اقتربت صلاة ${prayer.labelAr}",
                    spoken = "باقي $preOffset دقيقة على أذان صلاة ${prayer.labelAr} في ${daily.city.nameAr}",
                    timeHHMM = preHHMM,
                    mode = preMode,
                    isSalawat = false
                )
            }
        }
    }

    fun cancelDailyPrayers() {
        for (key in PrayerKey.entries) {
            val keyLower = key.name.lowercase(Locale.US)
            cancel("prayer-$keyLower")
            cancel("prayer-pre-$keyLower")
        }
    }

    fun cancel(reminderId: String) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pending = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            pendingFlags
        )
        runCatching { alarmManager?.cancel(pending) }
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(workNameFor(reminderId)) }
    }

    private fun findNextFixedOccurrence(fixedTimes: List<String>): Calendar? {
        if (fixedTimes.isEmpty()) return null
        val now = System.currentTimeMillis()
        var best: Calendar? = null
        for (time in fixedTimes) {
            val parts = time.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: continue
            val m = parts.getOrNull(1)?.toIntOrNull() ?: continue
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
            }
            if (best == null || cal.timeInMillis < best.timeInMillis) {
                best = cal
            }
        }
        return best
    }

    private fun scheduleExactAt(
        requestId: String,
        triggerAtMillis: Long,
        title: String,
        spoken: String,
        timeHHMM: String,
        mode: String,
        isSalawat: Boolean
    ) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ID, requestId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_SPOKEN, spoken)
            putExtra(EXTRA_TIME, timeHHMM)
            putExtra(EXTRA_MODE, mode)
            putExtra(EXTRA_IS_SALAWAT, isSalawat)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestId.hashCode(),
            intent,
            pendingFlags
        )

        val am = alarmManager
        if (am != null) {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                am.canScheduleExactAlarms()
            if (canExact) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        am.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                        )
                    } else {
                        am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                    return
                } catch (_: SecurityException) {
                    // Fall through to inexact idle-safe alarm on Android 12+ when exact alarm permission is revoked
                } catch (_: IllegalStateException) {
                    // Fall through to WorkManager safety fallback
                }
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
                return
            } catch (_: SecurityException) {
                // Fall through to WorkManager safety fallback
            } catch (_: IllegalStateException) {
                // Fall through to WorkManager safety fallback
            }
        }

        // Safe cross-version WorkManager fallback if AlarmManager cannot schedule
        val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val input = Data.Builder()
            .putString(EXTRA_ID, requestId)
            .putString(EXTRA_TITLE, title)
            .putString(EXTRA_SPOKEN, spoken)
            .putString(EXTRA_TIME, timeHHMM)
            .putString(EXTRA_MODE, mode)
            .putBoolean(EXTRA_IS_SALAWAT, isSalawat)
            .build()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workNameFor(requestId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun workNameFor(requestId: String): String = "hidaya_fallback_$requestId"

    companion object {
        const val SALAWAT_REMINDER_ID = "rem-salawat"
        const val SALAWAT_SNOOZE_ID = "rem-salawat-snooze"
        const val FRIDAY_SALAWAT_REMINDER_ID = "rem-friday-salawat"
        const val EXTRA_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_SPOKEN = "extra_reminder_spoken"
        const val EXTRA_TIME = "extra_reminder_time"
        const val EXTRA_MODE = "extra_reminder_mode"
        const val EXTRA_IS_SALAWAT = "extra_is_salawat"
    }
}
