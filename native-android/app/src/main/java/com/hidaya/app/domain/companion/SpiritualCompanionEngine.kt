package com.hidaya.app.domain.companion

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

enum class CompanionMood(
    val id: String,
    val labelAr: String,
    val promptAr: String
) {
    SERENITY("serenity", "طمأنينة", "لسكينة القلب وهدوء البال"),
    GRATITUDE("gratitude", "شكر", "لاستحضار النعم والامتنان"),
    EASE("ease", "تيسير", "لتفريج الهم وتيسير الأمر"),
    FORGIVENESS("forgiveness", "استغفار", "لتجديد التوبة وخفة الروح"),
    KHUSHU("khushu", "خشوع", "لحضور القلب والقرب من الله"),
    TRAVEL("travel", "سفر", "للحفظ والبركة في الطريق");

    companion object {
        fun fromId(id: String?): CompanionMood =
            entries.firstOrNull { it.id == id } ?: SERENITY
    }
}

enum class TimeBucket(val labelAr: String) {
    DAWN("وقت السحر والفجر"),
    MORNING("أجواء الصباح"),
    DAY("منتصف اليوم"),
    EVENING("سكينة المساء"),
    NIGHT("هدوء الليل")
}

data class CompanionSuggestion(
    val id: String,
    val mood: CompanionMood,
    val kindAr: String,
    val textAr: String,
    val noteAr: String,
    val recommendedCount: Int? = null,
    val preferredTimes: List<TimeBucket> = emptyList()
)

data class SpiritualReflection(
    val id: String,
    val mood: CompanionMood,
    val text: String,
    val suggestionText: String? = null,
    val createdAt: Long
)

object SpiritualCompanionEngine {

    val allSuggestions: List<CompanionSuggestion> = listOf(
        // طمأنينة
        CompanionSuggestion(
            id = "ser-1",
            mood = CompanionMood.SERENITY,
            kindAr = "ذكر",
            textAr = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            noteAr = "ردّدها بهدوء مع تنفس عميق واستشعار معيتها.",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.EVENING, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "ser-2",
            mood = CompanionMood.SERENITY,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ نَفْسًا بِكَ مُطْمَئِنَّةً، تُؤْمِنُ بِلِقَائِكَ وَتَرْضَى بِقَضَائِكَ.",
            noteAr = "مناسب عند القلق أو قبل النوم.",
            preferredTimes = listOf(TimeBucket.EVENING, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "ser-3",
            mood = CompanionMood.SERENITY,
            kindAr = "ذكر",
            textAr = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
            noteAr = "تفويض صادق يسكّن الصدر ويعين على الثبات.",
            recommendedCount = 7,
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY)
        ),
        CompanionSuggestion(
            id = "ser-4",
            mood = CompanionMood.SERENITY,
            kindAr = "دعاء",
            textAr = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            noteAr = "من جوامع أدعية السكينة والتوكل.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.MORNING, TimeBucket.EVENING)
        ),

        // شكر
        CompanionSuggestion(
            id = "gra-1",
            mood = CompanionMood.GRATITUDE,
            kindAr = "ذكر",
            textAr = "الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ",
            noteAr = "استحضر نعمة واحدة في يومك واشكر الله عليها.",
            recommendedCount = 33,
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY, TimeBucket.EVENING)
        ),
        CompanionSuggestion(
            id = "gra-2",
            mood = CompanionMood.GRATITUDE,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.",
            noteAr = "دعاء نبوي عظيم يُقال عقب الصلوات وفي كل حين.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.DAY, TimeBucket.EVENING)
        ),
        CompanionSuggestion(
            id = "gra-3",
            mood = CompanionMood.GRATITUDE,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ مَا أَصْبَحَ بِي مِنْ نِعْمَةٍ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ.",
            noteAr = "وفي المساء يُقال: «ما أمسى بي».",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.EVENING)
        ),
        CompanionSuggestion(
            id = "gra-4",
            mood = CompanionMood.GRATITUDE,
            kindAr = "ذكر",
            textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            noteAr = "كلمتان خفيفتان على اللسان ثقيلتان في الميزان.",
            recommendedCount = 10,
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY, TimeBucket.NIGHT)
        ),

        // تيسير
        CompanionSuggestion(
            id = "eas-1",
            mood = CompanionMood.EASE,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا.",
            noteAr = "ادعُ به قبل أي عمل مهم أو قرار.",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY)
        ),
        CompanionSuggestion(
            id = "eas-2",
            mood = CompanionMood.EASE,
            kindAr = "دعاء",
            textAr = "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي.",
            noteAr = "دعاء قصير يفتح القلب وييسر الخطى.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.MORNING, TimeBucket.DAY)
        ),
        CompanionSuggestion(
            id = "eas-3",
            mood = CompanionMood.EASE,
            kindAr = "ذكر",
            textAr = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            noteAr = "كنز من كنوز الجنة وسبب في الإعانة والتوفيق.",
            recommendedCount = 10,
            preferredTimes = listOf(TimeBucket.DAY, TimeBucket.EVENING)
        ),
        CompanionSuggestion(
            id = "eas-4",
            mood = CompanionMood.EASE,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ التَّوْفِيقَ وَالسَّدَادَ، وَالْبَرَكَةَ فِي الْوَقْتِ وَالْعَمَلِ.",
            noteAr = "مناسب لبداية المهام أو طلب الفرج.",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY)
        ),

        // استغفار
        CompanionSuggestion(
            id = "for-1",
            mood = CompanionMood.FORGIVENESS,
            kindAr = "ذكر",
            textAr = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
            noteAr = "الاستغفار يفتح أبواب الرحمة ويجلي غبار اليوم.",
            recommendedCount = 33,
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.EVENING, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "for-2",
            mood = CompanionMood.FORGIVENESS,
            kindAr = "دعاء",
            textAr = "رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ.",
            noteAr = "جمع بين طلب المغفرة والبر بالوالدين.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "for-3",
            mood = CompanionMood.FORGIVENESS,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.",
            noteAr = "دعاء رقيق يُردَّد في الليل وأوقات الإجابة.",
            preferredTimes = listOf(TimeBucket.EVENING, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "for-4",
            mood = CompanionMood.FORGIVENESS,
            kindAr = "ذكر",
            textAr = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            noteAr = "دعوة ذي النون عند الكرب ومراجعة النفس.",
            recommendedCount = 7,
            preferredTimes = listOf(TimeBucket.DAY, TimeBucket.EVENING, TimeBucket.NIGHT)
        ),

        // خشوع
        CompanionSuggestion(
            id = "khu-1",
            mood = CompanionMood.KHUSHU,
            kindAr = "دعاء",
            textAr = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ.",
            noteAr = "من أكثر ما كان يدعو به النبي ﷺ.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "khu-2",
            mood = CompanionMood.KHUSHU,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ قَلْبٍ لَا يَخْشَعُ، وَدُعَاءٍ لَا يُسْمَعُ.",
            noteAr = "لحظة صدق قبل الصلاة أو بعدها.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.EVENING, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "khu-3",
            mood = CompanionMood.KHUSHU,
            kindAr = "ذكر",
            textAr = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
            noteAr = "الباقيات الصالحات — ردّدها بتأنٍّ وحضور قلب.",
            recommendedCount = 10,
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.EVENING, TimeBucket.NIGHT)
        ),
        CompanionSuggestion(
            id = "khu-4",
            mood = CompanionMood.KHUSHU,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ أَنِرْ قَلْبِي بِذِكْرِكَ، وَارْزُقْنِي لَذَّةَ مُنَاجَاتِكَ.",
            noteAr = "استشعر القرب في هدوء اللحظة.",
            preferredTimes = listOf(TimeBucket.DAWN, TimeBucket.NIGHT)
        ),

        // سفر
        CompanionSuggestion(
            id = "trv-1",
            mood = CompanionMood.TRAVEL,
            kindAr = "دعاء",
            textAr = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ.",
            noteAr = "بداية دعاء السفر المبارك.",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY, TimeBucket.EVENING)
        ),
        CompanionSuggestion(
            id = "trv-2",
            mood = CompanionMood.TRAVEL,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ.",
            noteAr = "للحفظ وتيسير الطريق.",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY)
        ),
        CompanionSuggestion(
            id = "trv-3",
            mood = CompanionMood.TRAVEL,
            kindAr = "دعاء",
            textAr = "أَسْتَوْدِعُ اللَّهَ دِينَكُمْ وَأَمَانَتَكُمْ وَخَوَاتِيمَ أَعْمَالِكُمْ.",
            noteAr = "عند توديع الأهل والأحبة أو الانطلاق.",
            preferredTimes = listOf(TimeBucket.MORNING, TimeBucket.DAY, TimeBucket.EVENING)
        ),
        CompanionSuggestion(
            id = "trv-4",
            mood = CompanionMood.TRAVEL,
            kindAr = "دعاء",
            textAr = "اللَّهُمَّ أَنْتَ الصَّاحِبُ فِي السَّفَرِ، وَالْخَلِيفَةُ فِي الْأَهْلِ.",
            noteAr = "طمأنينة للمسافر وأهله.",
            preferredTimes = listOf(TimeBucket.DAY, TimeBucket.EVENING, TimeBucket.NIGHT)
        )
    )

    fun currentTimeBucket(now: LocalTime = LocalTime.now()): TimeBucket = when (now.hour) {
        in 3..5 -> TimeBucket.DAWN
        in 6..11 -> TimeBucket.MORNING
        in 12..16 -> TimeBucket.DAY
        in 17..20 -> TimeBucket.EVENING
        else -> TimeBucket.NIGHT
    }

    fun suggestionsForMood(mood: CompanionMood, bucket: TimeBucket = currentTimeBucket()): List<CompanionSuggestion> {
        val pool = allSuggestions.filter { it.mood == mood }
        val matching = pool.filter { bucket in it.preferredTimes }
        val others = pool.filter { bucket !in it.preferredTimes }
        return matching + others
    }

    fun formatTimestampAr(millis: Long): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
        val day = dt.dayOfMonth.toString().padStart(2, '0')
        val month = dt.monthValue.toString().padStart(2, '0')
        val year = dt.year
        val hour24 = dt.hour
        val min = dt.minute.toString().padStart(2, '0')
        val period = if (hour24 >= 12) "م" else "ص"
        val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return "$day/$month/$year · $h12:$min $period"
    }
}

/**
 * Isolated offline SharedPreferences store so Spiritual Companion reflections never
 * alter Backup/Restore schema or existing PreferencesDataStore fields.
 */
object SpiritualReflectionsStore {
    private const val PREFS_NAME = "hidaya_spiritual_companion"
    private const val KEY_REFLECTIONS = "reflections_json"
    private const val KEY_LAST_MOOD = "last_mood"
    private const val MAX_ITEMS = 60

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLastMood(context: Context): CompanionMood =
        CompanionMood.fromId(prefs(context).getString(KEY_LAST_MOOD, CompanionMood.SERENITY.id))

    fun saveLastMood(context: Context, mood: CompanionMood) {
        prefs(context).edit().putString(KEY_LAST_MOOD, mood.id).apply()
    }

    fun loadReflections(context: Context): List<SpiritualReflection> {
        val raw = prefs(context).getString(KEY_REFLECTIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SpiritualReflection>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val text = obj.optString("text").takeIf { it.isNotBlank() } ?: continue
                val createdAt = obj.optLong("createdAt", 0L)
                if (createdAt <= 0L) continue
                val suggestionText = obj.optString("suggestionText").takeIf { it.isNotBlank() }
                result.add(
                    SpiritualReflection(
                        id = id,
                        mood = CompanionMood.fromId(obj.optString("mood")),
                        text = text,
                        suggestionText = suggestionText,
                        createdAt = createdAt
                    )
                )
            }
            result.sortedByDescending { it.createdAt }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun persist(context: Context, list: List<SpiritualReflection>) {
        val arr = JSONArray()
        list.take(MAX_ITEMS).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("mood", entry.mood.id)
                    put("text", entry.text)
                    entry.suggestionText?.let { put("suggestionText", it) }
                    put("createdAt", entry.createdAt)
                }
            )
        }
        prefs(context).edit().putString(KEY_REFLECTIONS, arr.toString()).apply()
    }

    fun addReflection(
        context: Context,
        mood: CompanionMood,
        text: String,
        suggestionText: String?
    ): List<SpiritualReflection> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return loadReflections(context)
        val entry = SpiritualReflection(
            id = "ref-${UUID.randomUUID()}",
            mood = mood,
            text = cleaned.take(500),
            suggestionText = suggestionText?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = System.currentTimeMillis()
        )
        val updated = (listOf(entry) + loadReflections(context)).take(MAX_ITEMS)
        persist(context, updated)
        return updated
    }

    fun deleteReflection(context: Context, id: String): List<SpiritualReflection> {
        val updated = loadReflections(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }
}
