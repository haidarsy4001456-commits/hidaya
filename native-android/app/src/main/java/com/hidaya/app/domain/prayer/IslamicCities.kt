package com.hidaya.app.domain.prayer

enum class PrayerCalcMethodId(
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaIntervalMinutes: Int? = null
) {
    UMM_AL_QURA("أم القرى (السعودية)", 18.5, ishaIntervalMinutes = 90),
    EGYPTIAN("الهيئة المصرية للمساحة", 19.5, ishaAngle = 17.5),
    MWL("رابطة العالم الإسلامي", 18.0, ishaAngle = 17.0),
    KARACHI("جامعة العلوم الإسلامية (كراتشي)", 18.0, ishaAngle = 18.0),
    DIYANET("رئاسة الشؤون الدينية (تركيا)", 18.0, ishaAngle = 17.0),
    GULF("توقيت الخليج العربي", 19.5, ishaIntervalMinutes = 90)
}

data class IslamicCity(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val lat: Double,
    val lng: Double,
    val utcOffsetHours: Double,
    val method: PrayerCalcMethodId
)

object IslamicCitiesCatalog {
    const val DEFAULT_CITY_ID = "riyadh"

    val all: List<IslamicCity> = listOf(
        // Arabian Peninsula & Gulf
        IslamicCity("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        IslamicCity("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6112, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        IslamicCity("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        IslamicCity("jeddah", "جدة", "السعودية", 21.4858, 39.1925, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        IslamicCity("dammam", "الدمام", "السعودية", 26.4207, 50.0888, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        IslamicCity("dubai", "دبي", "الإمارات", 25.2048, 55.2708, 4.0, PrayerCalcMethodId.GULF),
        IslamicCity("abudhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, 4.0, PrayerCalcMethodId.GULF),
        IslamicCity("doha", "الدوحة", "قطر", 25.2854, 51.5310, 3.0, PrayerCalcMethodId.GULF),
        IslamicCity("kuwait", "الكويت", "الكويت", 29.3759, 47.9774, 3.0, PrayerCalcMethodId.GULF),
        IslamicCity("manama", "المنامة", "البحرين", 26.2285, 50.5860, 3.0, PrayerCalcMethodId.GULF),
        IslamicCity("muscat", "مسقط", "عُمان", 23.5880, 58.3829, 4.0, PrayerCalcMethodId.GULF),
        IslamicCity("sanaa", "صنعاء", "اليمن", 15.3694, 44.1910, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        IslamicCity("aden", "عدن", "اليمن", 12.7855, 45.0187, 3.0, PrayerCalcMethodId.UMM_AL_QURA),
        // Levant & Iraq
        IslamicCity("damascus", "دمشق", "سوريا", 33.5138, 36.2765, 3.0, PrayerCalcMethodId.MWL),
        IslamicCity("aleppo", "حلب", "سوريا", 36.2021, 37.1343, 3.0, PrayerCalcMethodId.MWL),
        IslamicCity("homs", "حمص", "سوريا", 34.7324, 36.7137, 3.0, PrayerCalcMethodId.MWL),
        IslamicCity("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, 2.0, PrayerCalcMethodId.EGYPTIAN),
        IslamicCity("gaza", "غزة", "فلسطين", 31.5017, 34.4668, 2.0, PrayerCalcMethodId.EGYPTIAN),
        IslamicCity("amman", "عمّان", "الأردن", 31.9454, 35.9284, 3.0, PrayerCalcMethodId.MWL),
        IslamicCity("beirut", "بيروت", "لبنان", 33.8938, 35.5018, 2.0, PrayerCalcMethodId.MWL),
        IslamicCity("baghdad", "بغداد", "العراق", 33.3152, 44.3661, 3.0, PrayerCalcMethodId.MWL),
        IslamicCity("basra", "البصرة", "العراق", 30.5085, 47.7804, 3.0, PrayerCalcMethodId.MWL),
        IslamicCity("erbil", "أربيل", "العراق", 36.1911, 44.0092, 3.0, PrayerCalcMethodId.MWL),
        // Nile Valley & North Africa
        IslamicCity("cairo", "القاهرة", "مصر", 30.0444, 31.2357, 2.0, PrayerCalcMethodId.EGYPTIAN),
        IslamicCity("alexandria", "الإسكندرية", "مصر", 31.2001, 29.9187, 2.0, PrayerCalcMethodId.EGYPTIAN),
        IslamicCity("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, 2.0, PrayerCalcMethodId.EGYPTIAN),
        IslamicCity("tripoli", "طرابلس", "ليبيا", 32.8872, 13.1913, 2.0, PrayerCalcMethodId.EGYPTIAN),
        IslamicCity("tunis", "تونس", "تونس", 36.8065, 10.1815, 1.0, PrayerCalcMethodId.MWL),
        IslamicCity("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, 1.0, PrayerCalcMethodId.MWL),
        IslamicCity("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, 1.0, PrayerCalcMethodId.MWL),
        IslamicCity("rabat", "الرباط", "المغرب", 34.0209, -6.8416, 1.0, PrayerCalcMethodId.MWL),
        IslamicCity("nouakchott", "نواكشوط", "موريتانيا", 18.0735, -15.9582, 0.0, PrayerCalcMethodId.MWL),
        IslamicCity("mogadishu", "مقديشو", "الصومال", 2.0469, 45.3182, 3.0, PrayerCalcMethodId.MWL),
        // Wider Islamic World
        IslamicCity("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, 3.0, PrayerCalcMethodId.DIYANET),
        IslamicCity("ankara", "أنقرة", "تركيا", 39.9334, 32.8597, 3.0, PrayerCalcMethodId.DIYANET),
        IslamicCity("jakarta", "جاكرتا", "إندونيسيا", -6.2088, 106.8456, 7.0, PrayerCalcMethodId.MWL),
        IslamicCity("kualalumpur", "كوالالمبور", "ماليزيا", 3.1390, 101.6869, 8.0, PrayerCalcMethodId.MWL),
        IslamicCity("karachi", "كراتشي", "باكستان", 24.8607, 67.0011, 5.0, PrayerCalcMethodId.KARACHI),
        IslamicCity("london", "لندن", "بريطانيا", 51.5074, -0.1278, 0.0, PrayerCalcMethodId.MWL)
    )

    fun findById(id: String?): IslamicCity =
        all.firstOrNull { it.id == id } ?: all.first { it.id == DEFAULT_CITY_ID }
}

fun IslamicCity.withCoordinatesOverride(
    customLat: Double?,
    customLng: Double?,
    customLabel: String?
): IslamicCity {
    if (customLat == null || customLng == null) return this
    val safeLabel = customLabel?.takeIf { it.isNotBlank() } ?: "موقعي الحالي"
    return copy(
        id = "gps-${String.format(java.util.Locale.US, "%.2f_%.2f", customLat, customLng)}",
        nameAr = safeLabel,
        countryAr = "GPS",
        lat = customLat,
        lng = customLng
    )
}
