/**
 * Verified curated offline Quranic verses for «آية اليوم» card.
 * Cycles deterministically by local calendar day (no network required).
 */

export interface DailyAyah {
  text: string;
  surahRef: string;
}

export const DAILY_AYAHS: DailyAyah[] = [
  { text: 'فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ', surahRef: 'البقرة: 152' },
  { text: 'أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ', surahRef: 'الرعد: 28' },
  { text: 'إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا', surahRef: 'الأحزاب: 56' },
  { text: 'فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا', surahRef: 'الشرح: 5–6' },
  { text: 'رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ', surahRef: 'البقرة: 201' },
  { text: 'وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ', surahRef: 'الطلاق: 3' },
  { text: 'وَقُل رَّبِّ زِدْنِي عِلْمًا', surahRef: 'طه: 114' },
  { text: 'وَسَارِعُوا إِلَىٰ مَغْفِرَةٍ مِّن رَّبِّكُمْ وَجَنَّةٍ عَرْضُهَا السَّمَاوَاتُ وَالْأَرْضُ', surahRef: 'آل عمران: 133' },
  { text: 'رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي', surahRef: 'طه: 25–26' },
  { text: 'لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا', surahRef: 'البقرة: 286' },
  { text: 'وَبَشِّرِ الصَّابِرِينَ', surahRef: 'البقرة: 155' },
  { text: 'يَا أَيُّهَا الَّذِينَ آمَنُوا اذْكُرُوا اللَّهَ ذِكْرًا كَثِيرًا ۝ وَسَبِّحُوهُ بُكْرَةً وَأَصِيلًا', surahRef: 'الأحزاب: 41–42' },
];

export function getDailyAyah(date: Date = new Date()): DailyAyah {
  const start = new Date(date.getFullYear(), 0, 0);
  const diff = date.getTime() - start.getTime();
  const dayOfYear = Math.floor(diff / 86400000);
  return DAILY_AYAHS[Math.abs(dayOfYear) % DAILY_AYAHS.length];
}
