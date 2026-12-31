export type CompanionMoodId =
  | 'serenity'
  | 'gratitude'
  | 'ease'
  | 'forgiveness'
  | 'khushu'
  | 'travel';

export type TimeBucket = 'dawn' | 'morning' | 'day' | 'evening' | 'night';

export interface CompanionMood {
  id: CompanionMoodId;
  labelAr: string;
  promptAr: string;
}

export interface CompanionSuggestion {
  id: string;
  mood: CompanionMoodId;
  kindAr: 'ذكر' | 'دعاء';
  textAr: string;
  noteAr: string;
  recommendedCount?: number;
  preferredTimes?: TimeBucket[];
}

export interface SpiritualReflection {
  id: string;
  mood: CompanionMoodId;
  text: string;
  suggestionText?: string;
  createdAt: number;
}

export const COMPANION_MOODS: CompanionMood[] = [
  { id: 'serenity', labelAr: 'طمأنينة', promptAr: 'لسكينة القلب وهدوء البال' },
  { id: 'gratitude', labelAr: 'شكر', promptAr: 'لاستحضار النعم والامتنان' },
  { id: 'ease', labelAr: 'تيسير', promptAr: 'لتفريج الهم وتيسير الأمر' },
  { id: 'forgiveness', labelAr: 'استغفار', promptAr: 'لتجديد التوبة وخفة الروح' },
  { id: 'khushu', labelAr: 'خشوع', promptAr: 'لحضور القلب والقرب من الله' },
  { id: 'travel', labelAr: 'سفر', promptAr: 'للحفظ والبركة في الطريق' },
];

export const COMPANION_SUGGESTIONS: CompanionSuggestion[] = [
  // طمأنينة
  {
    id: 'ser-1',
    mood: 'serenity',
    kindAr: 'ذكر',
    textAr: 'أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ',
    noteAr: 'ردّدها بهدوء مع تنفس عميق واستشعار معيتها.',
    preferredTimes: ['morning', 'evening', 'night'],
  },
  {
    id: 'ser-2',
    mood: 'serenity',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ إِنِّي أَسْأَلُكَ نَفْسًا بِكَ مُطْمَئِنَّةً، تُؤْمِنُ بِلِقَائِكَ وَتَرْضَى بِقَضَائِكَ.',
    noteAr: 'مناسب عند القلق أو قبل النوم.',
    preferredTimes: ['evening', 'night'],
  },
  {
    id: 'ser-3',
    mood: 'serenity',
    kindAr: 'ذكر',
    textAr: 'حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ',
    noteAr: 'تفويض صادق يسكّن الصدر ويعين على الثبات.',
    recommendedCount: 7,
    preferredTimes: ['morning', 'day'],
  },
  {
    id: 'ser-4',
    mood: 'serenity',
    kindAr: 'دعاء',
    textAr: 'يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.',
    noteAr: 'من جوامع أدعية السكينة والتوكل.',
    preferredTimes: ['dawn', 'morning', 'evening'],
  },

  // شكر
  {
    id: 'gra-1',
    mood: 'gratitude',
    kindAr: 'ذكر',
    textAr: 'الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ',
    noteAr: 'استحضر نعمة واحدة في يومك واشكر الله عليها.',
    recommendedCount: 33,
    preferredTimes: ['morning', 'day', 'evening'],
  },
  {
    id: 'gra-2',
    mood: 'gratitude',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.',
    noteAr: 'دعاء نبوي عظيم يُقال عقب الصلوات وفي كل حين.',
    preferredTimes: ['dawn', 'day', 'evening'],
  },
  {
    id: 'gra-3',
    mood: 'gratitude',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ مَا أَصْبَحَ بِي مِنْ نِعْمَةٍ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ.',
    noteAr: 'وفي المساء يُقال: «ما أمسى بي».',
    preferredTimes: ['morning', 'evening'],
  },
  {
    id: 'gra-4',
    mood: 'gratitude',
    kindAr: 'ذكر',
    textAr: 'سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ',
    noteAr: 'كلمتان خفيفتان على اللسان ثقيلتان في الميزان.',
    recommendedCount: 10,
    preferredTimes: ['morning', 'day', 'night'],
  },

  // تيسير
  {
    id: 'eas-1',
    mood: 'ease',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا.',
    noteAr: 'ادعُ به قبل أي عمل مهم أو قرار.',
    preferredTimes: ['morning', 'day'],
  },
  {
    id: 'eas-2',
    mood: 'ease',
    kindAr: 'دعاء',
    textAr: 'رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي.',
    noteAr: 'دعاء قصير يفتح القلب وييسر الخطى.',
    preferredTimes: ['dawn', 'morning', 'day'],
  },
  {
    id: 'eas-3',
    mood: 'ease',
    kindAr: 'ذكر',
    textAr: 'لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ',
    noteAr: 'كنز من كنوز الجنة وسبب في الإعانة والتوفيق.',
    recommendedCount: 10,
    preferredTimes: ['day', 'evening'],
  },
  {
    id: 'eas-4',
    mood: 'ease',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ إِنِّي أَسْأَلُكَ التَّوْفِيقَ وَالسَّدَادَ، وَالْبَرَكَةَ فِي الْوَقْتِ وَالْعَمَلِ.',
    noteAr: 'مناسب لبداية المهام أو طلب الفرج.',
    preferredTimes: ['morning', 'day'],
  },

  // استغفار
  {
    id: 'for-1',
    mood: 'forgiveness',
    kindAr: 'ذكر',
    textAr: 'أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ',
    noteAr: 'الاستغفار يفتح أبواب الرحمة ويجلي غبار اليوم.',
    recommendedCount: 33,
    preferredTimes: ['dawn', 'evening', 'night'],
  },
  {
    id: 'for-2',
    mood: 'forgiveness',
    kindAr: 'دعاء',
    textAr: 'رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ.',
    noteAr: 'جمع بين طلب المغفرة والبر بالوالدين.',
    preferredTimes: ['dawn', 'night'],
  },
  {
    id: 'for-3',
    mood: 'forgiveness',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.',
    noteAr: 'دعاء رقيق يُردَّد في الليل وأوقات الإجابة.',
    preferredTimes: ['evening', 'night'],
  },
  {
    id: 'for-4',
    mood: 'forgiveness',
    kindAr: 'ذكر',
    textAr: 'لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ',
    noteAr: 'دعوة ذي النون عند الكرب ومراجعة النفس.',
    recommendedCount: 7,
    preferredTimes: ['day', 'evening', 'night'],
  },

  // خشوع
  {
    id: 'khu-1',
    mood: 'khushu',
    kindAr: 'دعاء',
    textAr: 'يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ.',
    noteAr: 'من أكثر ما كان يدعو به النبي ﷺ.',
    preferredTimes: ['dawn', 'night'],
  },
  {
    id: 'khu-2',
    mood: 'khushu',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ قَلْبٍ لَا يَخْشَعُ، وَدُعَاءٍ لَا يُسْمَعُ.',
    noteAr: 'لحظة صدق قبل الصلاة أو بعدها.',
    preferredTimes: ['dawn', 'evening', 'night'],
  },
  {
    id: 'khu-3',
    mood: 'khushu',
    kindAr: 'ذكر',
    textAr: 'سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ',
    noteAr: 'الباقيات الصالحات — ردّدها بتأنٍّ وحضور قلب.',
    recommendedCount: 10,
    preferredTimes: ['morning', 'evening', 'night'],
  },
  {
    id: 'khu-4',
    mood: 'khushu',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ أَنِرْ قَلْبِي بِذِكْرِكَ، وَارْزُقْنِي لَذَّةَ مُنَاجَاتِكَ.',
    noteAr: 'استشعر القرب في هدوء اللحظة.',
    preferredTimes: ['dawn', 'night'],
  },

  // سفر
  {
    id: 'trv-1',
    mood: 'travel',
    kindAr: 'دعاء',
    textAr: 'سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ.',
    noteAr: 'بداية دعاء السفر المبارك.',
    preferredTimes: ['morning', 'day', 'evening'],
  },
  {
    id: 'trv-2',
    mood: 'travel',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ.',
    noteAr: 'للحفظ وتيسير الطريق.',
    preferredTimes: ['morning', 'day'],
  },
  {
    id: 'trv-3',
    mood: 'travel',
    kindAr: 'دعاء',
    textAr: 'أَسْتَوْدِعُ اللَّهَ دِينَكُمْ وَأَمَانَتَكُمْ وَخَوَاتِيمَ أَعْمَالِكُمْ.',
    noteAr: 'عند توديع الأهل والأحبة أو الانطلاق.',
    preferredTimes: ['morning', 'day', 'evening'],
  },
  {
    id: 'trv-4',
    mood: 'travel',
    kindAr: 'دعاء',
    textAr: 'اللَّهُمَّ أَنْتَ الصَّاحِبُ فِي السَّفَرِ، وَالْخَلِيفَةُ فِي الْأَهْلِ.',
    noteAr: 'طمأنينة للمسافر وأهله.',
    preferredTimes: ['day', 'evening', 'night'],
  },
];

const REFLECTIONS_STORAGE_KEY = 'hidaya_spiritual_reflections_v1';
const LAST_MOOD_STORAGE_KEY = 'hidaya_spiritual_last_mood_v1';
const MAX_REFLECTIONS = 60;

export function getTimeOfDayBucket(date: Date = new Date()): TimeBucket {
  const hour = date.getHours();
  if (hour >= 3 && hour < 6) return 'dawn';
  if (hour >= 6 && hour < 12) return 'morning';
  if (hour >= 12 && hour < 17) return 'day';
  if (hour >= 17 && hour < 21) return 'evening';
  return 'night';
}

export function getTimeBucketLabelAr(bucket: TimeBucket): string {
  switch (bucket) {
    case 'dawn':
      return 'وقت السحر والفجر';
    case 'morning':
      return 'أجواء الصباح';
    case 'day':
      return 'منتصف اليوم';
    case 'evening':
      return 'سكينة المساء';
    default:
      return 'هدوء الليل';
  }
}

export function getMoodById(id: CompanionMoodId): CompanionMood {
  return COMPANION_MOODS.find((m) => m.id === id) ?? COMPANION_MOODS[0];
}

export function getSuggestionsForMood(
  mood: CompanionMoodId,
  bucket: TimeBucket = getTimeOfDayBucket()
): CompanionSuggestion[] {
  const pool = COMPANION_SUGGESTIONS.filter((s) => s.mood === mood);
  // Prioritize suggestions suited to the current time of day while keeping full offline rotation
  const matching = pool.filter((s) => s.preferredTimes?.includes(bucket));
  const others = pool.filter((s) => !s.preferredTimes?.includes(bucket));
  return [...matching, ...others];
}

export function loadLastMood(): CompanionMoodId {
  try {
    const raw = window.localStorage.getItem(LAST_MOOD_STORAGE_KEY);
    if (COMPANION_MOODS.some((m) => m.id === raw)) {
      return raw as CompanionMoodId;
    }
  } catch {
    // ignore storage errors
  }
  return 'serenity';
}

export function saveLastMood(mood: CompanionMoodId): void {
  try {
    window.localStorage.setItem(LAST_MOOD_STORAGE_KEY, mood);
  } catch {
    // ignore storage errors
  }
}

export function loadSpiritualReflections(): SpiritualReflection[] {
  try {
    const raw = window.localStorage.getItem(REFLECTIONS_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter(
        (item): item is SpiritualReflection =>
          Boolean(item) &&
          typeof item.id === 'string' &&
          typeof item.text === 'string' &&
          typeof item.createdAt === 'number' &&
          COMPANION_MOODS.some((m) => m.id === item.mood)
      )
      .sort((a, b) => b.createdAt - a.createdAt);
  } catch {
    return [];
  }
}

function persistReflections(list: SpiritualReflection[]): void {
  try {
    window.localStorage.setItem(
      REFLECTIONS_STORAGE_KEY,
      JSON.stringify(list.slice(0, MAX_REFLECTIONS))
    );
  } catch {
    // ignore quota errors
  }
}

export function addSpiritualReflection(
  mood: CompanionMoodId,
  text: string,
  suggestionText?: string
): SpiritualReflection[] {
  const trimmed = text.trim();
  if (!trimmed) return loadSpiritualReflections();
  const entry: SpiritualReflection = {
    id: `ref-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    mood,
    text: trimmed.slice(0, 500),
    suggestionText: suggestionText?.trim() || undefined,
    createdAt: Date.now(),
  };
  const updated = [entry, ...loadSpiritualReflections()].slice(0, MAX_REFLECTIONS);
  persistReflections(updated);
  return updated;
}

export function deleteSpiritualReflection(id: string): SpiritualReflection[] {
  const updated = loadSpiritualReflections().filter((item) => item.id !== id);
  persistReflections(updated);
  return updated;
}

export function formatReflectionDateAr(timestamp: number): string {
  const d = new Date(timestamp);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  const hours = d.getHours();
  const mins = String(d.getMinutes()).padStart(2, '0');
  const period = hours >= 12 ? 'م' : 'ص';
  const h12 = hours % 12 === 0 ? 12 : hours % 12;
  return `${day}/${month}/${year} · ${h12}:${mins} ${period}`;
}
