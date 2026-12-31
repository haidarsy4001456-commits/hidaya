package com.hidaya.app.domain.prayer

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.Locale

enum class PrayerSyncStatus {
    IDLE, SYNCING, SYNCED, OFFLINE_FALLBACK
}

/**
 * Zero-dependency online prayer times sync client using the free public AlAdhan API,
 * backed by SharedPreferences caching so synced timings continue working offline.
 */
object OnlinePrayerSyncService {
    private const val PREFS_NAME = "hidaya_online_prayer_cache_v1"
    private const val TIMEOUT_MS = 8_000
    private val HHMM_REGEX = Regex("^(\\d{1,2}):(\\d{2})")

    private fun methodIdFor(method: PrayerCalcMethodId): Int = when (method) {
        PrayerCalcMethodId.UMM_AL_QURA -> 4
        PrayerCalcMethodId.EGYPTIAN -> 5
        PrayerCalcMethodId.MWL -> 3
        PrayerCalcMethodId.KARACHI -> 1
        PrayerCalcMethodId.DIYANET -> 13
        PrayerCalcMethodId.GULF -> 8
    }

    fun buildCacheKey(
        city: IslamicCity,
        date: LocalDate,
        asrHanafi: Boolean
    ): String {
        val latKey = String.format(Locale.US, "%.2f", city.lat)
        val lngKey = String.format(Locale.US, "%.2f", city.lng)
        return "${date}_${city.id}_${latKey}_${lngKey}_${city.method.name}_${if (asrHanafi) 1 else 0}"
    }

    fun parseTimeToMinutes(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val match = HHMM_REGEX.find(raw.trim()) ?: return null
        val hh = match.groupValues[1].toIntOrNull() ?: return null
        val mm = match.groupValues[2].toIntOrNull() ?: return null
        if (hh !in 0..23 || mm !in 0..59) return null
        return hh * 60 + mm
    }

    internal fun parseAlAdhanJson(
        rawJson: String,
        city: IslamicCity,
        date: LocalDate
    ): DailyPrayerTimes? {
        val root = JSONObject(rawJson)
        val timings = root.optJSONObject("data")?.optJSONObject("timings") ?: return null
        val fajr = parseTimeToMinutes(timings.optString("Fajr")) ?: return null
        val sunrise = parseTimeToMinutes(timings.optString("Sunrise")) ?: return null
        val dhuhr = parseTimeToMinutes(timings.optString("Dhuhr")) ?: return null
        val asr = parseTimeToMinutes(timings.optString("Asr")) ?: return null
        val maghrib = parseTimeToMinutes(timings.optString("Maghrib")) ?: return null
        val isha = parseTimeToMinutes(timings.optString("Isha")) ?: return null

        if (!(fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha)) {
            return null
        }

        val items = listOf(
            PrayerKey.FAJR to fajr,
            PrayerKey.DHUHR to dhuhr,
            PrayerKey.ASR to asr,
            PrayerKey.MAGHRIB to maghrib,
            PrayerKey.ISHA to isha
        ).map { (key, min) ->
            PrayerScheduleItem(
                key = key,
                labelAr = key.labelAr,
                minutesSinceMidnight = min,
                time24 = PrayerTimesEngine.formatMinutesTo24(min),
                time12Ar = PrayerTimesEngine.formatMinutesTo12Ar(min)
            )
        }

        return DailyPrayerTimes(
            city = city,
            dateKey = date.toString(),
            sunriseMinutes = sunrise,
            prayers = items,
            qiblaBearingDeg = PrayerTimesEngine.calculateQiblaBearing(city.lat, city.lng)
        )
    }

    fun loadCached(
        context: Context,
        city: IslamicCity,
        date: LocalDate,
        asrHanafi: Boolean
    ): DailyPrayerTimes? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = buildCacheKey(city, date, asrHanafi)
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { parseAlAdhanJson(raw, city, date) }.getOrNull()
    }

    suspend fun fetchAndCache(
        context: Context,
        city: IslamicCity,
        date: LocalDate = LocalDate.now(),
        asrHanafi: Boolean = false
    ): DailyPrayerTimes? = withContext(Dispatchers.IO) {
        val ddmmyyyy = String.format(Locale.US, "%02d-%02d-%04d", date.dayOfMonth, date.monthValue, date.year)
        val method = methodIdFor(city.method)
        val school = if (asrHanafi) 1 else 0
        val urlStr = "https://api.aladhan.com/v1/timings/$ddmmyyyy?latitude=${city.lat}&longitude=${city.lng}&method=$method&school=$school"

        val conn = (URL(urlStr).openConnection() as? HttpURLConnection) ?: return@withContext null
        try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.requestMethod = "GET"
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val parsed = parseAlAdhanJson(body, city, date) ?: return@withContext null
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(buildCacheKey(city, date, asrHanafi), body).apply()
            parsed
        } catch (_: Throwable) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
