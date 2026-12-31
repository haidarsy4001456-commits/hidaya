export interface QuranSurahMeta {
  number: number;
  nameAr: string;
  totalAyahs: number;
}

/** Complete 114-Surah offline catalog (Hafs an Asim — 6,236 total ayahs). */
export const QURAN_SURAHS: QuranSurahMeta[] = [
  { number: 1, nameAr: 'الفاتحة', totalAyahs: 7 },
  { number: 2, nameAr: 'البقرة', totalAyahs: 286 },
  { number: 3, nameAr: 'آل عمران', totalAyahs: 200 },
  { number: 4, nameAr: 'النساء', totalAyahs: 176 },
  { number: 5, nameAr: 'المائدة', totalAyahs: 120 },
  { number: 6, nameAr: 'الأنعام', totalAyahs: 165 },
  { number: 7, nameAr: 'الأعراف', totalAyahs: 206 },
  { number: 8, nameAr: 'الأنفال', totalAyahs: 75 },
  { number: 9, nameAr: 'التوبة', totalAyahs: 129 },
  { number: 10, nameAr: 'يونس', totalAyahs: 109 },
  { number: 11, nameAr: 'هود', totalAyahs: 123 },
  { number: 12, nameAr: 'يوسف', totalAyahs: 111 },
  { number: 13, nameAr: 'الرعد', totalAyahs: 43 },
  { number: 14, nameAr: 'إبراهيم', totalAyahs: 52 },
  { number: 15, nameAr: 'الحجر', totalAyahs: 99 },
  { number: 16, nameAr: 'النحل', totalAyahs: 128 },
  { number: 17, nameAr: 'الإسراء', totalAyahs: 111 },
  { number: 18, nameAr: 'الكهف', totalAyahs: 110 },
  { number: 19, nameAr: 'مريم', totalAyahs: 98 },
  { number: 20, nameAr: 'طه', totalAyahs: 135 },
  { number: 21, nameAr: 'الأنبياء', totalAyahs: 112 },
  { number: 22, nameAr: 'الحج', totalAyahs: 78 },
  { number: 23, nameAr: 'المؤمنون', totalAyahs: 118 },
  { number: 24, nameAr: 'النور', totalAyahs: 64 },
  { number: 25, nameAr: 'الفرقان', totalAyahs: 77 },
  { number: 26, nameAr: 'الشعراء', totalAyahs: 227 },
  { number: 27, nameAr: 'النمل', totalAyahs: 93 },
  { number: 28, nameAr: 'القصص', totalAyahs: 88 },
  { number: 29, nameAr: 'العنكبوت', totalAyahs: 69 },
  { number: 30, nameAr: 'الروم', totalAyahs: 60 },
  { number: 31, nameAr: 'لقمان', totalAyahs: 34 },
  { number: 32, nameAr: 'السجدة', totalAyahs: 30 },
  { number: 33, nameAr: 'الأحزاب', totalAyahs: 73 },
  { number: 34, nameAr: 'سبأ', totalAyahs: 54 },
  { number: 35, nameAr: 'فاطر', totalAyahs: 45 },
  { number: 36, nameAr: 'يس', totalAyahs: 83 },
  { number: 37, nameAr: 'الصافات', totalAyahs: 182 },
  { number: 38, nameAr: 'ص', totalAyahs: 88 },
  { number: 39, nameAr: 'الزمر', totalAyahs: 75 },
  { number: 40, nameAr: 'غافر', totalAyahs: 85 },
  { number: 41, nameAr: 'فصلت', totalAyahs: 54 },
  { number: 42, nameAr: 'الشورى', totalAyahs: 53 },
  { number: 43, nameAr: 'الزخرف', totalAyahs: 89 },
  { number: 44, nameAr: 'الدخان', totalAyahs: 59 },
  { number: 45, nameAr: 'الجاثية', totalAyahs: 37 },
  { number: 46, nameAr: 'الأحقاف', totalAyahs: 35 },
  { number: 47, nameAr: 'محمد', totalAyahs: 38 },
  { number: 48, nameAr: 'الفتح', totalAyahs: 29 },
  { number: 49, nameAr: 'الحجرات', totalAyahs: 18 },
  { number: 50, nameAr: 'ق', totalAyahs: 45 },
  { number: 51, nameAr: 'الذاريات', totalAyahs: 60 },
  { number: 52, nameAr: 'الطور', totalAyahs: 49 },
  { number: 53, nameAr: 'النجم', totalAyahs: 62 },
  { number: 54, nameAr: 'القمر', totalAyahs: 55 },
  { number: 55, nameAr: 'الرحمن', totalAyahs: 78 },
  { number: 56, nameAr: 'الواقعة', totalAyahs: 96 },
  { number: 57, nameAr: 'الحديد', totalAyahs: 29 },
  { number: 58, nameAr: 'المجادلة', totalAyahs: 22 },
  { number: 59, nameAr: 'الحشر', totalAyahs: 24 },
  { number: 60, nameAr: 'الممتحنة', totalAyahs: 13 },
  { number: 61, nameAr: 'الصف', totalAyahs: 14 },
  { number: 62, nameAr: 'الجمعة', totalAyahs: 11 },
  { number: 63, nameAr: 'المنافقون', totalAyahs: 11 },
  { number: 64, nameAr: 'التغابن', totalAyahs: 18 },
  { number: 65, nameAr: 'الطلاق', totalAyahs: 12 },
  { number: 66, nameAr: 'التحريم', totalAyahs: 12 },
  { number: 67, nameAr: 'الملك', totalAyahs: 30 },
  { number: 68, nameAr: 'القلم', totalAyahs: 52 },
  { number: 69, nameAr: 'الحاقة', totalAyahs: 52 },
  { number: 70, nameAr: 'المعارج', totalAyahs: 44 },
  { number: 71, nameAr: 'نوح', totalAyahs: 28 },
  { number: 72, nameAr: 'الجن', totalAyahs: 28 },
  { number: 73, nameAr: 'المزمل', totalAyahs: 20 },
  { number: 74, nameAr: 'المدثر', totalAyahs: 56 },
  { number: 75, nameAr: 'القيامة', totalAyahs: 40 },
  { number: 76, nameAr: 'الإنسان', totalAyahs: 31 },
  { number: 77, nameAr: 'المرسلات', totalAyahs: 50 },
  { number: 78, nameAr: 'النبأ', totalAyahs: 40 },
  { number: 79, nameAr: 'النازعات', totalAyahs: 46 },
  { number: 80, nameAr: 'عبس', totalAyahs: 42 },
  { number: 81, nameAr: 'التكوير', totalAyahs: 29 },
  { number: 82, nameAr: 'الانفطار', totalAyahs: 19 },
  { number: 83, nameAr: 'المطففين', totalAyahs: 36 },
  { number: 84, nameAr: 'الانشقاق', totalAyahs: 25 },
  { number: 85, nameAr: 'البروج', totalAyahs: 22 },
  { number: 86, nameAr: 'الطارق', totalAyahs: 17 },
  { number: 87, nameAr: 'الأعلى', totalAyahs: 19 },
  { number: 88, nameAr: 'الغاشية', totalAyahs: 26 },
  { number: 89, nameAr: 'الفجر', totalAyahs: 30 },
  { number: 90, nameAr: 'البلد', totalAyahs: 20 },
  { number: 91, nameAr: 'الشمس', totalAyahs: 15 },
  { number: 92, nameAr: 'الليل', totalAyahs: 21 },
  { number: 93, nameAr: 'الضحى', totalAyahs: 11 },
  { number: 94, nameAr: 'الشرح', totalAyahs: 8 },
  { number: 95, nameAr: 'التين', totalAyahs: 8 },
  { number: 96, nameAr: 'العلق', totalAyahs: 19 },
  { number: 97, nameAr: 'القدر', totalAyahs: 5 },
  { number: 98, nameAr: 'البينة', totalAyahs: 8 },
  { number: 99, nameAr: 'الزلزلة', totalAyahs: 8 },
  { number: 100, nameAr: 'العاديات', totalAyahs: 11 },
  { number: 101, nameAr: 'القارعة', totalAyahs: 11 },
  { number: 102, nameAr: 'التكاثر', totalAyahs: 8 },
  { number: 103, nameAr: 'العصر', totalAyahs: 3 },
  { number: 104, nameAr: 'الهمزة', totalAyahs: 9 },
  { number: 105, nameAr: 'الفيل', totalAyahs: 5 },
  { number: 106, nameAr: 'قريش', totalAyahs: 4 },
  { number: 107, nameAr: 'الماعون', totalAyahs: 7 },
  { number: 108, nameAr: 'الكوثر', totalAyahs: 3 },
  { number: 109, nameAr: 'الكافرون', totalAyahs: 6 },
  { number: 110, nameAr: 'النصر', totalAyahs: 3 },
  { number: 111, nameAr: 'المسد', totalAyahs: 5 },
  { number: 112, nameAr: 'الإخلاص', totalAyahs: 4 },
  { number: 113, nameAr: 'الفلق', totalAyahs: 5 },
  { number: 114, nameAr: 'الناس', totalAyahs: 6 },
];

export const DEFAULT_WIRD_SURAH_NUMBER = 18; // سورة الكهف

export function getSurahByNumber(num?: number | null): QuranSurahMeta {
  return (
    QURAN_SURAHS.find((s) => s.number === num) ??
    QURAN_SURAHS.find((s) => s.number === DEFAULT_WIRD_SURAH_NUMBER)!
  );
}

export function computeWirdProgress(surahNumber: number, currentAyah: number): {
  surah: QuranSurahMeta;
  clampedAyah: number;
  percent: number;
  label: string;
} {
  const surah = getSurahByNumber(surahNumber);
  const clampedAyah = Math.max(0, Math.min(surah.totalAyahs, Math.round(currentAyah)));
  const percent =
    surah.totalAyahs > 0
      ? Math.min(100, Math.max(0, Math.round((clampedAyah / surah.totalAyahs) * 100)))
      : 0;
  return {
    surah,
    clampedAyah,
    percent,
    label: `سورة ${surah.nameAr} - آية ${clampedAyah}`,
  };
}
