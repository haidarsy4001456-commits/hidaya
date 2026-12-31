package com.hidaya.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.hidaya.app.data.local.ReminderAlertMode
import java.util.Locale

data class DeviceReliabilityStatus(
    val notificationsEnabled: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryUnrestricted: Boolean,
    val manufacturerLabelAr: String,
    val manufacturerKey: String
)

/**
 * Checks real-device notification reliability requirements (especially Xiaomi MIUI/HyperOS,
 * Huawei EMUI, and Samsung One UI), opens vendor-specific autostart/battery settings, and
 * schedules a 10-second delayed outside-app test alarm through the real AlarmManager path.
 */
object DeviceReliabilityHelper {

    fun readStatus(context: Context): DeviceReliabilityStatus {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val exactAlarmsAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
        val pm = context.getSystemService(PowerManager::class.java)
        val batteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
        val rawMaker = (Build.MANUFACTURER ?: "").lowercase(Locale.US)
        val (key, label) = when {
            rawMaker.contains("xiaomi") || rawMaker.contains("redmi") || rawMaker.contains("poco") ->
                "xiaomi" to "شاومي"
            rawMaker.contains("huawei") || rawMaker.contains("honor") ->
                "huawei" to "هواوي"
            rawMaker.contains("samsung") ->
                "samsung" to "سامسونج"
            rawMaker.contains("oppo") || rawMaker.contains("realme") || rawMaker.contains("oneplus") ->
                "oppo" to "أوبو / ريلمي"
            else ->
                "other" to "الجهاز"
        }
        return DeviceReliabilityStatus(
            notificationsEnabled = notificationsEnabled,
            exactAlarmsAllowed = exactAlarmsAllowed,
            batteryUnrestricted = batteryUnrestricted,
            manufacturerLabelAr = label,
            manufacturerKey = key
        )
    }

    fun openBatteryExemption(context: Context) {
        val pkgUri = Uri.fromParts("package", context.packageName, null)
        val direct = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply { data = pkgUri }
        } else null
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = pkgUri }
        startFirstSupported(context, listOfNotNull(direct, list, details))
    }

    fun openExactAlarmSettings(context: Context) {
        val pkgUri = Uri.fromParts("package", context.packageName, null)
        val exact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply { data = pkgUri }
        } else null
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = pkgUri }
        startFirstSupported(context, listOfNotNull(exact, details))
    }

    fun openNotificationSettings(context: Context) {
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else null
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        startFirstSupported(context, listOfNotNull(notif, details))
    }

    fun openOemAutostartSettings(context: Context) {
        val maker = (Build.MANUFACTURER ?: "").lowercase(Locale.US)
        val candidates = mutableListOf<Intent>()
        when {
            maker.contains("xiaomi") || maker.contains("redmi") || maker.contains("poco") -> {
                candidates += Intent().setComponent(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                )
            }
            maker.contains("huawei") || maker.contains("honor") -> {
                candidates += Intent().setComponent(
                    ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                    )
                )
                candidates += Intent().setComponent(
                    ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.optimize.process.ProtectActivity"
                    )
                )
            }
            maker.contains("oppo") || maker.contains("realme") -> {
                candidates += Intent().setComponent(
                    ComponentName(
                        "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                    )
                )
            }
        }
        // Samsung One UI and universal fallback: App Info -> Battery -> Unrestricted
        candidates += Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        startFirstSupported(context, candidates)
    }

    /**
     * Schedules a real background AlarmManager broadcast for 10 seconds in the future
     * so users can close the app / lock the screen and verify delivery on physical hardware.
     */
    fun scheduleOutsideAppTestInSeconds(context: Context, seconds: Int = 10): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        val triggerAt = System.currentTimeMillis() + seconds.coerceIn(5, 60) * 1000L
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_ID, "test-outside-10s")
            putExtra(ReminderScheduler.EXTRA_TITLE, "اختبار خلفية هداية — ناجح")
            putExtra(ReminderScheduler.EXTRA_SPOKEN, "وصل هذا الإشعار خارج التطبيق عبر نظام التنبيهات بنجاح.")
            putExtra(ReminderScheduler.EXTRA_TIME, "الآن")
            putExtra(ReminderScheduler.EXTRA_MODE, ReminderAlertMode.CHIME.name)
            putExtra(ReminderScheduler.EXTRA_IS_SALAWAT, false)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            "test-outside-10s".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        return runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
            true
        }.getOrElse {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                true
            }.getOrDefault(false)
        }
    }

    private fun startFirstSupported(context: Context, intents: List<Intent>) {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching { context.startActivity(intent); true }.getOrDefault(false)
            if (started) return
        }
    }
}
