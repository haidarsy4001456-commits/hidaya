package com.hidaya.app.data.prefs

enum class CounterDisplayMode {
    BEADS, MECHANICAL, RING, DIGITAL, ZEN
}

enum class BeadMaterial {
    PEARL, AMBER, EMERALD, AQEEQ, OBSIDIAN, WOOD
}

enum class AppThemeMode {
    DARK_EMERALD, IVORY_LIGHT
}

enum class SalawatScheduleMode {
    INTERVAL, FIXED_TIMES, SMART_RANDOM
}

enum class HapticStrength {
    OFF, LIGHT, MEDIUM, STRONG
}

enum class RingFinish {
    EMERALD, OBSIDIAN, IVORY
}

enum class NumeralStyle {
    /** UI label: "الأرقام الإنجليزية (123)" -> Western / Latin digits (0-9). */
    WESTERN,
    /** UI label: "الأرقام العربية (١٢٣)" -> Eastern Arabic / Arabic-Indic digits (٠-٩). */
    HINDI
}

fun formatNumeral(value: Any, style: NumeralStyle): String {
    val raw = value.toString()
    val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(raw.length) {
        for (ch in raw) {
            when {
                style == NumeralStyle.HINDI && ch in '0'..'9' -> append(arabicIndicDigits[ch - '0'])
                style != NumeralStyle.HINDI && ch in '٠'..'٩' -> append(('0' + (ch - '٠')))
                else -> append(ch)
            }
        }
    }
}

data class QuietHoursConfig(
    val enabled: Boolean = true,
    val startHHMM: String = "23:00",
    val endHHMM: String = "05:00",
    val allowPrayersDuringQuietHours: Boolean = true
) {
    fun contains(timeHHMM: String): Boolean {
        if (!enabled) return false
        val target = toMinutes(timeHHMM)
        val start = toMinutes(startHHMM)
        val end = toMinutes(endHHMM)
        if (start == end) return false
        return if (start < end) target in start until end
        else target >= start || target < end
    }

    fun shouldSilence(timeHHMM: String, isPrayer: Boolean = false): Boolean {
        if (!enabled) return false
        if (isPrayer && allowPrayersDuringQuietHours) return false
        return contains(timeHHMM)
    }

    private fun toMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}

data class SalawatScheduleConfig(
    val enabled: Boolean = true,
    val mode: SalawatScheduleMode = SalawatScheduleMode.INTERVAL,
    val intervalMinutes: Int = 15,
    val fixedTimes: List<String> = listOf("08:00", "12:30", "17:00", "21:00"),
    val randomMinMinutes: Int = 25,
    val randomMaxMinutes: Int = 65,
    val customAudioName: String? = null,
    val customAudioUri: String? = null,
    val respectSilentMode: Boolean = true
) {
    companion object {
        val ALLOWED_INTERVALS = listOf(5, 15, 30, 60, 120, 180, 240)
    }
}

enum class PrayerSourceMode {
    OFFLINE, ONLINE
}

data class PrayerSettingsConfig(
    val cityId: String = "riyadh",
    val asrHanafi: Boolean = false,
    val alertsEnabled: Boolean = true,
    val preAlertMinutes: Int = 0,
    val prayerAlertMode: String = "ADHAN", // ADHAN, CHIME, SILENT
    val sourceMode: PrayerSourceMode = PrayerSourceMode.OFFLINE,
    val lastSyncedAt: Long = 0L,
    val fajrAlert: Boolean = true,
    val dhuhrAlert: Boolean = true,
    val asrAlert: Boolean = true,
    val maghribAlert: Boolean = true,
    val ishaAlert: Boolean = true,
    val dailyWirdLabel: String = "سورة الكهف - آية 15",
    val dailyWirdPercent: Int = 14,
    val dailyWirdSurahNumber: Int = 18,
    val dailyWirdSurahName: String = "الكهف",
    val dailyWirdCurrentAyah: Int = 15,
    val dailyWirdTotalAyahs: Int = 110,
    val customLat: Double? = null,
    val customLng: Double? = null,
    val customLocationLabel: String? = null,
    val customAdhanUri: String? = null,
    val customAdhanName: String? = null
) {
    companion object {
        val ALLOWED_PRE_ALERT_MINUTES = listOf(0, 5, 10, 15, 20, 30)
        val ALLOWED_ALERT_MODES = listOf("ADHAN", "CHIME", "SILENT")
    }
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK_EMERALD,
    val counterDisplayMode: CounterDisplayMode = CounterDisplayMode.BEADS,
    val beadMaterial: BeadMaterial = BeadMaterial.PEARL,
    val activeDhikrId: String = "dhikr-salawat",
    val sessionCount: Int = 0,
    val volumeKeysEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val soundEnabled: Boolean = true,
    val autoAdvanceWird: Boolean = true,
    val ringFinish: RingFinish = RingFinish.EMERALD,
    val dailyDhikrGoal: Int = 300,
    val dailySalawatGoal: Int = 100,
    val salawatReminderEnabled: Boolean = true,
    val salawatIntervalMinutes: Int = 15,
    val salawatSchedule: SalawatScheduleConfig = SalawatScheduleConfig(),
    val quietHours: QuietHoursConfig = QuietHoursConfig(),
    val prayerSettings: PrayerSettingsConfig = PrayerSettingsConfig(),
    val numeralStyle: NumeralStyle = NumeralStyle.WESTERN,
    val fridaySalawatEnabled: Boolean = true
)
