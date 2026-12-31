package com.hidaya.app.domain.wird

import kotlin.math.roundToInt

data class QuranSurahMeta(
    val number: Int,
    val nameAr: String,
    val totalAyahs: Int
)

data class WirdProgressSnapshot(
    val surah: QuranSurahMeta,
    val currentAyah: Int,
    val percent: Int,
    val label: String
)

/**
 * Complete 114-Surah offline catalog (Hafs an Asim — 6,236 total ayahs)
 * powering the interactive Daily Wird tracker with zero network dependency.
 */
object QuranSurahsCatalog {
    const val DEFAULT_SURAH_NUMBER = 18 // سورة الكهف

    val all: List<QuranSurahMeta> = listOf(
        QuranSurahMeta(1, "الفاتحة", 7),
        QuranSurahMeta(2, "البقرة", 286),
        QuranSurahMeta(3, "آل عمران", 200),
        QuranSurahMeta(4, "النساء", 176),
        QuranSurahMeta(5, "المائدة", 120),
        QuranSurahMeta(6, "الأنعام", 165),
        QuranSurahMeta(7, "الأعراف", 206),
        QuranSurahMeta(8, "الأنفال", 75),
        QuranSurahMeta(9, "التوبة", 129),
        QuranSurahMeta(10, "يونس", 109),
        QuranSurahMeta(11, "هود", 123),
        QuranSurahMeta(12, "يوسف", 111),
        QuranSurahMeta(13, "الرعد", 43),
        QuranSurahMeta(14, "إبراهيم", 52),
        QuranSurahMeta(15, "الحجر", 99),
        QuranSurahMeta(16, "النحل", 128),
        QuranSurahMeta(17, "الإسراء", 111),
        QuranSurahMeta(18, "الكهف", 110),
        QuranSurahMeta(19, "مريم", 98),
        QuranSurahMeta(20, "طه", 135),
        QuranSurahMeta(21, "الأنبياء", 112),
        QuranSurahMeta(22, "الحج", 78),
        QuranSurahMeta(23, "المؤمنون", 118),
        QuranSurahMeta(24, "النور", 64),
        QuranSurahMeta(25, "الفرقان", 77),
        QuranSurahMeta(26, "الشعراء", 227),
        QuranSurahMeta(27, "النمل", 93),
        QuranSurahMeta(28, "القصص", 88),
        QuranSurahMeta(29, "العنكبوت", 69),
        QuranSurahMeta(30, "الروم", 60),
        QuranSurahMeta(31, "لقمان", 34),
        QuranSurahMeta(32, "السجدة", 30),
        QuranSurahMeta(33, "الأحزاب", 73),
        QuranSurahMeta(34, "سبأ", 54),
        QuranSurahMeta(35, "فاطر", 45),
        QuranSurahMeta(36, "يس", 83),
        QuranSurahMeta(37, "الصافات", 182),
        QuranSurahMeta(38, "ص", 88),
        QuranSurahMeta(39, "الزمر", 75),
        QuranSurahMeta(40, "غافر", 85),
        QuranSurahMeta(41, "فصلت", 54),
        QuranSurahMeta(42, "الشورى", 53),
        QuranSurahMeta(43, "الزخرف", 89),
        QuranSurahMeta(44, "الدخان", 59),
        QuranSurahMeta(45, "الجاثية", 37),
        QuranSurahMeta(46, "الأحقاف", 35),
        QuranSurahMeta(47, "محمد", 38),
        QuranSurahMeta(48, "الفتح", 29),
        QuranSurahMeta(49, "الحجرات", 18),
        QuranSurahMeta(50, "ق", 45),
        QuranSurahMeta(51, "الذاريات", 60),
        QuranSurahMeta(52, "الطور", 49),
        QuranSurahMeta(53, "النجم", 62),
        QuranSurahMeta(54, "القمر", 55),
        QuranSurahMeta(55, "الرحمن", 78),
        QuranSurahMeta(56, "الواقعة", 96),
        QuranSurahMeta(57, "الحديد", 29),
        QuranSurahMeta(58, "المجادلة", 22),
        QuranSurahMeta(59, "الحشر", 24),
        QuranSurahMeta(60, "الممتحنة", 13),
        QuranSurahMeta(61, "الصف", 14),
        QuranSurahMeta(62, "الجمعة", 11),
        QuranSurahMeta(63, "المنافقون", 11),
        QuranSurahMeta(64, "التغابن", 18),
        QuranSurahMeta(65, "الطلاق", 12),
        QuranSurahMeta(66, "التحريم", 12),
        QuranSurahMeta(67, "الملك", 30),
        QuranSurahMeta(68, "القلم", 52),
        QuranSurahMeta(69, "الحاقة", 52),
        QuranSurahMeta(70, "المعارج", 44),
        QuranSurahMeta(71, "نوح", 28),
        QuranSurahMeta(72, "الجن", 28),
        QuranSurahMeta(73, "المزمل", 20),
        QuranSurahMeta(74, "المدثر", 56),
        QuranSurahMeta(75, "القيامة", 40),
        QuranSurahMeta(76, "الإنسان", 31),
        QuranSurahMeta(77, "المرسلات", 50),
        QuranSurahMeta(78, "النبأ", 40),
        QuranSurahMeta(79, "النازعات", 46),
        QuranSurahMeta(80, "عبس", 42),
        QuranSurahMeta(81, "التكوير", 29),
        QuranSurahMeta(82, "الانفطار", 19),
        QuranSurahMeta(83, "المطففين", 36),
        QuranSurahMeta(84, "الانشقاق", 25),
        QuranSurahMeta(85, "البروج", 22),
        QuranSurahMeta(86, "الطارق", 17),
        QuranSurahMeta(87, "الأعلى", 19),
        QuranSurahMeta(88, "الغاشية", 26),
        QuranSurahMeta(89, "الفجر", 30),
        QuranSurahMeta(90, "البلد", 20),
        QuranSurahMeta(91, "الشمس", 15),
        QuranSurahMeta(92, "الليل", 21),
        QuranSurahMeta(93, "الضحى", 11),
        QuranSurahMeta(94, "الشرح", 8),
        QuranSurahMeta(95, "التين", 8),
        QuranSurahMeta(96, "العلق", 19),
        QuranSurahMeta(97, "القدر", 5),
        QuranSurahMeta(98, "البينة", 8),
        QuranSurahMeta(99, "الزلزلة", 8),
        QuranSurahMeta(100, "العاديات", 11),
        QuranSurahMeta(101, "القارعة", 11),
        QuranSurahMeta(102, "التكاثر", 8),
        QuranSurahMeta(103, "العصر", 3),
        QuranSurahMeta(104, "الهمزة", 9),
        QuranSurahMeta(105, "الفيل", 5),
        QuranSurahMeta(106, "قريش", 4),
        QuranSurahMeta(107, "الماعون", 7),
        QuranSurahMeta(108, "الكوثر", 3),
        QuranSurahMeta(109, "الكافرون", 6),
        QuranSurahMeta(110, "النصر", 3),
        QuranSurahMeta(111, "المسد", 5),
        QuranSurahMeta(112, "الإخلاص", 4),
        QuranSurahMeta(113, "الفلق", 5),
        QuranSurahMeta(114, "الناس", 6)
    )

    fun findByNumber(number: Int): QuranSurahMeta =
        all.firstOrNull { it.number == number } ?: all.first { it.number == DEFAULT_SURAH_NUMBER }

    fun computeProgress(surahNumber: Int, currentAyah: Int): WirdProgressSnapshot {
        val surah = findByNumber(surahNumber)
        val clamped = currentAyah.coerceIn(0, surah.totalAyahs)
        val pct = if (surah.totalAyahs > 0) {
            ((clamped.toFloat() / surah.totalAyahs.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else 0
        return WirdProgressSnapshot(
            surah = surah,
            currentAyah = clamped,
            percent = pct,
            label = "سورة ${surah.nameAr} - آية $clamped"
        )
    }
}
