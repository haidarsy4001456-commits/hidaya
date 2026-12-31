package com.hidaya.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PreferencesDataStore(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISPLAY_MODE = stringPreferencesKey("counter_display_mode")
        val BEAD_MATERIAL = stringPreferencesKey("bead_material")
        val ACTIVE_DHIKR_ID = stringPreferencesKey("active_dhikr_id")
        val SESSION_COUNT = intPreferencesKey("session_count")
        val VOLUME_KEYS = booleanPreferencesKey("volume_keys_enabled")
        val HAPTIC = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val AUTO_ADVANCE_WIRD = booleanPreferencesKey("auto_advance_wird")
        val RING_FINISH = stringPreferencesKey("ring_finish")
        val DAILY_DHIKR_GOAL = intPreferencesKey("daily_dhikr_goal")
        val DAILY_SALAWAT_GOAL = intPreferencesKey("daily_salawat_goal")
        val NUMERAL_STYLE = stringPreferencesKey("numeral_style")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START = stringPreferencesKey("quiet_hours_start")
        val QUIET_END = stringPreferencesKey("quiet_hours_end")
        val QUIET_ALLOW_PRAYERS = booleanPreferencesKey("quiet_hours_allow_prayers")

        val SALAWAT_ENABLED = booleanPreferencesKey("salawat_enabled")
        val SALAWAT_MODE = stringPreferencesKey("salawat_mode")
        val SALAWAT_INTERVAL = intPreferencesKey("salawat_interval_minutes")
        val SALAWAT_FIXED_TIMES = stringPreferencesKey("salawat_fixed_times_csv")
        val SALAWAT_RANDOM_MIN = intPreferencesKey("salawat_random_min_minutes")
        val SALAWAT_RANDOM_MAX = intPreferencesKey("salawat_random_max_minutes")
        val SALAWAT_CUSTOM_NAME = stringPreferencesKey("salawat_custom_audio_name")
        val SALAWAT_CUSTOM_URI = stringPreferencesKey("salawat_custom_audio_uri")
        val SALAWAT_RESPECT_DND = booleanPreferencesKey("salawat_respect_silent_dnd")

        val PRAYER_CITY_ID = stringPreferencesKey("prayer_city_id")
        val PRAYER_ASR_HANAFI = booleanPreferencesKey("prayer_asr_hanafi")
        val PRAYER_ALERTS_ENABLED = booleanPreferencesKey("prayer_alerts_enabled")
        val PRAYER_PRE_ALERT_MINUTES = intPreferencesKey("prayer_pre_alert_minutes")
        val PRAYER_ALERT_MODE = stringPreferencesKey("prayer_alert_mode")
        val PRAYER_SOURCE_MODE = stringPreferencesKey("prayer_source_mode")
        val PRAYER_LAST_SYNCED_AT = longPreferencesKey("prayer_last_synced_at")
        val PRAYER_FAJR_ALERT = booleanPreferencesKey("prayer_fajr_alert")
        val PRAYER_DHUHR_ALERT = booleanPreferencesKey("prayer_dhuhr_alert")
        val PRAYER_ASR_ALERT = booleanPreferencesKey("prayer_asr_alert")
        val PRAYER_MAGHRIB_ALERT = booleanPreferencesKey("prayer_maghrib_alert")
        val PRAYER_ISHA_ALERT = booleanPreferencesKey("prayer_isha_alert")
        val DAILY_WIRD_LABEL = stringPreferencesKey("daily_wird_label")
        val DAILY_WIRD_PERCENT = intPreferencesKey("daily_wird_percent")
        val DAILY_WIRD_SURAH_NUM = intPreferencesKey("daily_wird_surah_num")
        val DAILY_WIRD_SURAH_NAME = stringPreferencesKey("daily_wird_surah_name")
        val DAILY_WIRD_CURRENT_AYAH = intPreferencesKey("daily_wird_current_ayah")
        val DAILY_WIRD_TOTAL_AYAHS = intPreferencesKey("daily_wird_total_ayahs")
        val PRAYER_CUSTOM_LAT = doublePreferencesKey("prayer_custom_lat")
        val PRAYER_CUSTOM_LNG = doublePreferencesKey("prayer_custom_lng")
        val PRAYER_CUSTOM_LABEL = stringPreferencesKey("prayer_custom_location_label")
        val PRAYER_CUSTOM_ADHAN_URI = stringPreferencesKey("prayer_custom_adhan_uri")
        val PRAYER_CUSTOM_ADHAN_NAME = stringPreferencesKey("prayer_custom_adhan_name")
        val FRIDAY_SALAWAT_ENABLED = booleanPreferencesKey("friday_salawat_enabled")
    }

    val preferencesFlow: Flow<AppPreferences> = dataStore.data.map { readFrom(it) }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        dataStore.edit { p ->
            val current = readFrom(p)
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.DISPLAY_MODE] = next.counterDisplayMode.name
            p[Keys.BEAD_MATERIAL] = next.beadMaterial.name
            p[Keys.ACTIVE_DHIKR_ID] = next.activeDhikrId
            p[Keys.SESSION_COUNT] = next.sessionCount.coerceAtLeast(0)
            p[Keys.VOLUME_KEYS] = next.volumeKeysEnabled
            p[Keys.HAPTIC] = next.hapticEnabled
            p[Keys.HAPTIC_STRENGTH] = next.hapticStrength.name
            p[Keys.SOUND] = next.soundEnabled
            p[Keys.AUTO_ADVANCE_WIRD] = next.autoAdvanceWird
            p[Keys.RING_FINISH] = next.ringFinish.name
            p[Keys.DAILY_DHIKR_GOAL] = next.dailyDhikrGoal.coerceIn(10, 10000)
            p[Keys.DAILY_SALAWAT_GOAL] = next.dailySalawatGoal.coerceIn(10, 10000)
            p[Keys.NUMERAL_STYLE] = next.numeralStyle.name
            p[Keys.QUIET_ENABLED] = next.quietHours.enabled
            p[Keys.QUIET_START] = next.quietHours.startHHMM
            p[Keys.QUIET_END] = next.quietHours.endHHMM
            p[Keys.QUIET_ALLOW_PRAYERS] = next.quietHours.allowPrayersDuringQuietHours

            val sched = next.salawatSchedule
            p[Keys.SALAWAT_ENABLED] = sched.enabled
            p[Keys.SALAWAT_MODE] = sched.mode.name
            p[Keys.SALAWAT_INTERVAL] = sched.intervalMinutes
            p[Keys.SALAWAT_FIXED_TIMES] = sched.fixedTimes.joinToString(",")
            p[Keys.SALAWAT_RANDOM_MIN] = sched.randomMinMinutes
            p[Keys.SALAWAT_RANDOM_MAX] = sched.randomMaxMinutes
            if (sched.customAudioName != null) p[Keys.SALAWAT_CUSTOM_NAME] = sched.customAudioName
            else p.remove(Keys.SALAWAT_CUSTOM_NAME)
            if (sched.customAudioUri != null) p[Keys.SALAWAT_CUSTOM_URI] = sched.customAudioUri
            else p.remove(Keys.SALAWAT_CUSTOM_URI)
            p[Keys.SALAWAT_RESPECT_DND] = sched.respectSilentMode

            val ps = next.prayerSettings
            p[Keys.PRAYER_CITY_ID] = ps.cityId
            p[Keys.PRAYER_ASR_HANAFI] = ps.asrHanafi
            p[Keys.PRAYER_ALERTS_ENABLED] = ps.alertsEnabled
            p[Keys.PRAYER_PRE_ALERT_MINUTES] = ps.preAlertMinutes.coerceIn(0, 60)
            p[Keys.PRAYER_ALERT_MODE] = ps.prayerAlertMode.takeIf { it in PrayerSettingsConfig.ALLOWED_ALERT_MODES } ?: "ADHAN"
            p[Keys.PRAYER_SOURCE_MODE] = ps.sourceMode.name
            p[Keys.PRAYER_LAST_SYNCED_AT] = ps.lastSyncedAt
            p[Keys.PRAYER_FAJR_ALERT] = ps.fajrAlert
            p[Keys.PRAYER_DHUHR_ALERT] = ps.dhuhrAlert
            p[Keys.PRAYER_ASR_ALERT] = ps.asrAlert
            p[Keys.PRAYER_MAGHRIB_ALERT] = ps.maghribAlert
            p[Keys.PRAYER_ISHA_ALERT] = ps.ishaAlert
            p[Keys.DAILY_WIRD_LABEL] = ps.dailyWirdLabel
            p[Keys.DAILY_WIRD_PERCENT] = ps.dailyWirdPercent.coerceIn(0, 100)
            p[Keys.DAILY_WIRD_SURAH_NUM] = ps.dailyWirdSurahNumber.coerceIn(1, 114)
            p[Keys.DAILY_WIRD_SURAH_NAME] = ps.dailyWirdSurahName
            p[Keys.DAILY_WIRD_CURRENT_AYAH] = ps.dailyWirdCurrentAyah.coerceAtLeast(0)
            p[Keys.DAILY_WIRD_TOTAL_AYAHS] = ps.dailyWirdTotalAyahs.coerceAtLeast(1)
            if (ps.customLat != null) p[Keys.PRAYER_CUSTOM_LAT] = ps.customLat
            else p.remove(Keys.PRAYER_CUSTOM_LAT)
            if (ps.customLng != null) p[Keys.PRAYER_CUSTOM_LNG] = ps.customLng
            else p.remove(Keys.PRAYER_CUSTOM_LNG)
            if (!ps.customLocationLabel.isNullOrBlank()) p[Keys.PRAYER_CUSTOM_LABEL] = ps.customLocationLabel
            else p.remove(Keys.PRAYER_CUSTOM_LABEL)
            if (!ps.customAdhanUri.isNullOrBlank()) p[Keys.PRAYER_CUSTOM_ADHAN_URI] = ps.customAdhanUri
            else p.remove(Keys.PRAYER_CUSTOM_ADHAN_URI)
            if (!ps.customAdhanName.isNullOrBlank()) p[Keys.PRAYER_CUSTOM_ADHAN_NAME] = ps.customAdhanName
            else p.remove(Keys.PRAYER_CUSTOM_ADHAN_NAME)
            p[Keys.FRIDAY_SALAWAT_ENABLED] = next.fridaySalawatEnabled
        }
    }

    private fun readFrom(p: Preferences): AppPreferences {
        val defaultSched = SalawatScheduleConfig()
        val fixedCsv = p[Keys.SALAWAT_FIXED_TIMES]
        val fixedTimes = if (fixedCsv.isNullOrBlank()) {
            defaultSched.fixedTimes
        } else {
            fixedCsv.split(",").map { it.trim() }.filter { TIME_REGEX.matches(it) }.distinct().sorted()
                .ifEmpty { defaultSched.fixedTimes }
        }
        val rawInterval = p[Keys.SALAWAT_INTERVAL] ?: defaultSched.intervalMinutes
        val safeInterval = if (rawInterval in SalawatScheduleConfig.ALLOWED_INTERVALS) rawInterval else 15

        val salawatEnabled = p[Keys.SALAWAT_ENABLED] ?: true
        val sched = SalawatScheduleConfig(
            enabled = salawatEnabled,
            mode = runCatching {
                SalawatScheduleMode.valueOf(p[Keys.SALAWAT_MODE] ?: SalawatScheduleMode.INTERVAL.name)
            }.getOrDefault(SalawatScheduleMode.INTERVAL),
            intervalMinutes = safeInterval,
            fixedTimes = fixedTimes,
            randomMinMinutes = (p[Keys.SALAWAT_RANDOM_MIN] ?: defaultSched.randomMinMinutes).coerceIn(5, 180),
            randomMaxMinutes = (p[Keys.SALAWAT_RANDOM_MAX] ?: defaultSched.randomMaxMinutes).coerceIn(10, 240),
            customAudioName = p[Keys.SALAWAT_CUSTOM_NAME],
            customAudioUri = p[Keys.SALAWAT_CUSTOM_URI],
            respectSilentMode = p[Keys.SALAWAT_RESPECT_DND] ?: true
        )

        return AppPreferences(
            themeMode = runCatching {
                AppThemeMode.valueOf(p[Keys.THEME_MODE] ?: AppThemeMode.DARK_EMERALD.name)
            }.getOrDefault(AppThemeMode.DARK_EMERALD),
            counterDisplayMode = runCatching {
                CounterDisplayMode.valueOf(p[Keys.DISPLAY_MODE] ?: CounterDisplayMode.BEADS.name)
            }.getOrDefault(CounterDisplayMode.BEADS),
            beadMaterial = runCatching {
                BeadMaterial.valueOf(p[Keys.BEAD_MATERIAL] ?: BeadMaterial.PEARL.name)
            }.getOrDefault(BeadMaterial.PEARL),
            activeDhikrId = p[Keys.ACTIVE_DHIKR_ID] ?: "dhikr-salawat",
            sessionCount = p[Keys.SESSION_COUNT] ?: 0,
            volumeKeysEnabled = p[Keys.VOLUME_KEYS] ?: true,
            hapticEnabled = p[Keys.HAPTIC] ?: true,
            hapticStrength = runCatching {
                HapticStrength.valueOf(p[Keys.HAPTIC_STRENGTH] ?: HapticStrength.MEDIUM.name)
            }.getOrDefault(HapticStrength.MEDIUM),
            soundEnabled = p[Keys.SOUND] ?: true,
            autoAdvanceWird = p[Keys.AUTO_ADVANCE_WIRD] ?: true,
            ringFinish = runCatching {
                RingFinish.valueOf(p[Keys.RING_FINISH] ?: RingFinish.EMERALD.name)
            }.getOrDefault(RingFinish.EMERALD),
            dailyDhikrGoal = (p[Keys.DAILY_DHIKR_GOAL] ?: 300).coerceIn(10, 10000),
            dailySalawatGoal = (p[Keys.DAILY_SALAWAT_GOAL] ?: 100).coerceIn(10, 10000),
            salawatReminderEnabled = salawatEnabled,
            salawatIntervalMinutes = safeInterval,
            salawatSchedule = sched,
            quietHours = QuietHoursConfig(
                enabled = p[Keys.QUIET_ENABLED] ?: true,
                startHHMM = p[Keys.QUIET_START] ?: "23:00",
                endHHMM = p[Keys.QUIET_END] ?: "05:00",
                allowPrayersDuringQuietHours = p[Keys.QUIET_ALLOW_PRAYERS] ?: true
            ),
            prayerSettings = PrayerSettingsConfig(
                cityId = p[Keys.PRAYER_CITY_ID] ?: "riyadh",
                asrHanafi = p[Keys.PRAYER_ASR_HANAFI] ?: false,
                alertsEnabled = p[Keys.PRAYER_ALERTS_ENABLED] ?: true,
                preAlertMinutes = (p[Keys.PRAYER_PRE_ALERT_MINUTES] ?: 0).takeIf {
                    it in PrayerSettingsConfig.ALLOWED_PRE_ALERT_MINUTES
                } ?: 0,
                prayerAlertMode = (p[Keys.PRAYER_ALERT_MODE] ?: "ADHAN").takeIf {
                    it in PrayerSettingsConfig.ALLOWED_ALERT_MODES
                } ?: "ADHAN",
                sourceMode = runCatching {
                    PrayerSourceMode.valueOf(p[Keys.PRAYER_SOURCE_MODE] ?: PrayerSourceMode.OFFLINE.name)
                }.getOrDefault(PrayerSourceMode.OFFLINE),
                lastSyncedAt = p[Keys.PRAYER_LAST_SYNCED_AT] ?: 0L,
                fajrAlert = p[Keys.PRAYER_FAJR_ALERT] ?: true,
                dhuhrAlert = p[Keys.PRAYER_DHUHR_ALERT] ?: true,
                asrAlert = p[Keys.PRAYER_ASR_ALERT] ?: true,
                maghribAlert = p[Keys.PRAYER_MAGHRIB_ALERT] ?: true,
                ishaAlert = p[Keys.PRAYER_ISHA_ALERT] ?: true,
                dailyWirdLabel = p[Keys.DAILY_WIRD_LABEL] ?: "سورة الكهف - آية 15",
                dailyWirdPercent = (p[Keys.DAILY_WIRD_PERCENT] ?: 14).coerceIn(0, 100),
                dailyWirdSurahNumber = (p[Keys.DAILY_WIRD_SURAH_NUM] ?: 18).coerceIn(1, 114),
                dailyWirdSurahName = p[Keys.DAILY_WIRD_SURAH_NAME] ?: "الكهف",
                dailyWirdCurrentAyah = (p[Keys.DAILY_WIRD_CURRENT_AYAH] ?: 15).coerceAtLeast(0),
                dailyWirdTotalAyahs = (p[Keys.DAILY_WIRD_TOTAL_AYAHS] ?: 110).coerceAtLeast(1),
                customLat = p[Keys.PRAYER_CUSTOM_LAT],
                customLng = p[Keys.PRAYER_CUSTOM_LNG],
                customLocationLabel = p[Keys.PRAYER_CUSTOM_LABEL],
                customAdhanUri = p[Keys.PRAYER_CUSTOM_ADHAN_URI],
                customAdhanName = p[Keys.PRAYER_CUSTOM_ADHAN_NAME]
            ),
            numeralStyle = runCatching {
                NumeralStyle.valueOf(p[Keys.NUMERAL_STYLE] ?: NumeralStyle.WESTERN.name)
            }.getOrDefault(NumeralStyle.WESTERN),
            fridaySalawatEnabled = p[Keys.FRIDAY_SALAWAT_ENABLED] ?: true
        )
    }

    companion object {
        private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")
    }
}
