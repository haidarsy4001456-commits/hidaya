import type {
  AthkarCategory,
  BeadMaterial,
  CounterDisplayMode,
  DhikrEntity,
  ReminderAlertMode,
  TasbihLogEntity,
} from '../types/hidaya';
import { formatLocalDateKey } from './soundAndTts';

export const ATHKAR_CATEGORY_LABELS: Record<AthkarCategory, string> = {
  morning: 'الصباح',
  evening: 'المساء',
  after_prayer: 'بعد الصلاة',
  sleep: 'النوم',
  wakeup: 'الاستيقاظ',
  general: 'عام',
};

export const ALERT_MODE_LABELS: Record<ReminderAlertMode, string> = {
  silent: 'صامت',
  chime: 'نغمة هادئة',
  tts: 'قراءة صوتية',
};

export const DAYS_OF_WEEK_AR: { value: number; short: string; full: string }[] = [
  { value: 0, short: 'ح', full: 'الأحد' },
  { value: 1, short: 'ن', full: 'الإثنين' },
  { value: 2, short: 'ث', full: 'الثلاثاء' },
  { value: 3, short: 'ر', full: 'الأربعاء' },
  { value: 4, short: 'خ', full: 'الخميس' },
  { value: 5, short: 'ج', full: 'الجمعة' },
  { value: 6, short: 'س', full: 'السبت' },
];

export const COUNTER_MODE_META: Record<
  CounterDisplayMode,
  { label: string; description: string }
> = {
  mechanical: {
    label: 'الكبس الميكانيكي',
    description: 'عدّادة مكة الزمردية الذهبية بشاشة LCD غائرة',
  },
  beads: {
    label: 'المسبحة الافتراضية',
    description: 'سبحة منحنية قابلة للنقر والسحب',
  },
  digital: {
    label: 'العداد الرقمي',
    description: 'شاشة ذهبية مضيئة بشريط تقدم متدرج',
  },
  ring: {
    label: 'الحلقة',
    description: 'مؤشر دائري هادئ لتقدم الدورة',
  },
  zen: {
    label: 'التركيز',
    description: 'شاشة كاملة خالية من المشتتات',
  },
};

export interface BeadMaterialStyle {
  label: string;
  swatch: string;
  gradientFrom: string;
  gradientVia: string;
  gradientTo: string;
  altFrom: string;
  altVia: string;
  altTo: string;
  activeGlow: string;
  stringColor: string;
  specHighlight: string;
}

export const BEAD_MATERIAL_META: Record<BeadMaterial, BeadMaterialStyle> = {
  pearl: {
    label: 'عاجي',
    swatch: '#E6DEC8',
    gradientFrom: '#FFFDF7',
    gradientVia: '#E6DAC0',
    gradientTo: '#AE9C78',
    altFrom: '#F5C469',
    altVia: '#BE751A',
    altTo: '#5E3204',
    activeGlow: 'rgba(224, 191, 115, 0.52)',
    stringColor: '#D8B467',
    specHighlight: 'rgba(255, 255, 255, 0.88)',
  },
  amber: {
    label: 'كهرمان',
    swatch: '#C98A2E',
    gradientFrom: '#F8D482',
    gradientVia: '#C67E1E',
    gradientTo: '#693B08',
    altFrom: '#FFF7E0',
    altVia: '#E5CFA2',
    altTo: '#9E8557',
    activeGlow: 'rgba(243, 199, 118, 0.55)',
    stringColor: '#D8B467',
    specHighlight: 'rgba(255, 248, 220, 0.65)',
  },
  emerald: {
    label: 'زمردي',
    swatch: '#1B6B56',
    gradientFrom: '#58C4A4',
    gradientVia: '#155A48',
    gradientTo: '#0A2E25',
    altFrom: '#F3D792',
    altVia: '#C59A43',
    altTo: '#6E5019',
    activeGlow: 'rgba(216, 180, 103, 0.48)',
    stringColor: '#D8B467',
    specHighlight: 'rgba(255, 255, 255, 0.46)',
  },
  aqeeq: {
    label: 'عقيق',
    swatch: '#7E241E',
    gradientFrom: '#C94D43',
    gradientVia: '#7C2019',
    gradientTo: '#3D0C08',
    altFrom: '#F5D89B',
    altVia: '#C79B46',
    altTo: '#6F4E17',
    activeGlow: 'rgba(216, 180, 103, 0.48)',
    stringColor: '#D8B467',
    specHighlight: 'rgba(255, 220, 210, 0.46)',
  },
  obsidian: {
    label: 'سبج',
    swatch: '#2C3438',
    gradientFrom: '#67747C',
    gradientVia: '#232A2E',
    gradientTo: '#0E1113',
    altFrom: '#EBD191',
    altVia: '#B88F3E',
    altTo: '#614617',
    activeGlow: 'rgba(216, 180, 103, 0.38)',
    stringColor: '#BFA05F',
    specHighlight: 'rgba(255, 255, 255, 0.4)',
  },
  wood: {
    label: 'عود',
    swatch: '#7B4F32',
    gradientFrom: '#B37E56',
    gradientVia: '#6F4529',
    gradientTo: '#3B2212',
    altFrom: '#F2D694',
    altVia: '#BD9445',
    altTo: '#654918',
    activeGlow: 'rgba(216, 180, 103, 0.4)',
    stringColor: '#C2A05E',
    specHighlight: 'rgba(255, 232, 204, 0.35)',
  },
};

export interface DailySeriesPoint {
  dateKey: string;
  label: string;
  count: number;
}

export interface HeatmapDayPoint {
  dateKey: string;
  count: number;
  level: 0 | 1 | 2 | 3 | 4;
}

export interface DhikrDistributionItem {
  dhikrId: string;
  text: string;
  count: number;
  percentage: number;
}

export interface StatsSummary {
  todayCount: number;
  weekCount: number;
  monthCount: number;
  allTimeCount: number;
  totalCycles: number;
  currentStreak: number;
  longestStreak: number;
  last7Days: DailySeriesPoint[];
  last30Days: DailySeriesPoint[];
  heatmapDays: HeatmapDayPoint[];
  dhikrDistribution: DhikrDistributionItem[];
}

function addDays(base: Date, delta: number): Date {
  const next = new Date(base.getFullYear(), base.getMonth(), base.getDate());
  next.setDate(next.getDate() + delta);
  return next;
}

function parseDateKey(dateKey: string): Date {
  const [y, m, d] = dateKey.split('-').map(Number);
  return new Date(y, (m || 1) - 1, d || 1);
}

const ARABIC_SHORT_WEEKDAYS = ['أحد', 'إثن', 'ثلا', 'أرب', 'خمي', 'جمع', 'سبت'];

function computeStreaks(
  dailyTotals: Map<string, number>,
  todayKey: string
): { currentStreak: number; longestStreak: number } {
  const activeDates = Array.from(dailyTotals.entries())
    .filter(([, count]) => count > 0)
    .map(([key]) => key)
    .sort();

  if (activeDates.length === 0) {
    return { currentStreak: 0, longestStreak: 0 };
  }

  let longestStreak = 1;
  let run = 1;
  for (let i = 1; i < activeDates.length; i++) {
    const prev = parseDateKey(activeDates[i - 1]);
    const curr = parseDateKey(activeDates[i]);
    const diffDays = Math.round(
      (curr.getTime() - prev.getTime()) / (1000 * 60 * 60 * 24)
    );
    if (diffDays === 1) {
      run += 1;
      if (run > longestStreak) longestStreak = run;
    } else if (diffDays > 1) {
      run = 1;
    }
  }

  const todayDate = parseDateKey(todayKey);
  const yesterdayKey = formatLocalDateKey(addDays(todayDate, -1));
  let cursor = dailyTotals.get(todayKey)
    ? todayDate
    : dailyTotals.get(yesterdayKey)
    ? addDays(todayDate, -1)
    : null;

  let currentStreak = 0;
  while (cursor) {
    const key = formatLocalDateKey(cursor);
    if ((dailyTotals.get(key) ?? 0) > 0) {
      currentStreak += 1;
      cursor = addDays(cursor, -1);
    } else {
      break;
    }
  }

  return { currentStreak, longestStreak };
}

export function computeStatsSummary(
  logs: TasbihLogEntity[],
  athkar: DhikrEntity[],
  todayDate: Date = new Date()
): StatsSummary {
  const todayKey = formatLocalDateKey(todayDate);
  const dailyTotals = new Map<string, number>();
  const dhikrTotals = new Map<string, number>();

  let allTimeCount = 0;
  let totalCycles = 0;

  for (const log of logs) {
    const count = Math.max(0, Number(log.count) || 0);
    const cycles = Math.max(0, Number(log.completedCycles) || 0);
    allTimeCount += count;
    totalCycles += cycles;
    dailyTotals.set(log.dateKey, (dailyTotals.get(log.dateKey) ?? 0) + count);
    if (count > 0) {
      dhikrTotals.set(log.dhikrId, (dhikrTotals.get(log.dhikrId) ?? 0) + count);
    }
  }

  const todayCount = dailyTotals.get(todayKey) ?? 0;

  const last7Days: DailySeriesPoint[] = [];
  let weekCount = 0;
  for (let i = 6; i >= 0; i--) {
    const d = addDays(todayDate, -i);
    const key = formatLocalDateKey(d);
    const count = dailyTotals.get(key) ?? 0;
    weekCount += count;
    last7Days.push({
      dateKey: key,
      label: i === 0 ? 'اليوم' : ARABIC_SHORT_WEEKDAYS[d.getDay()],
      count,
    });
  }

  const last30Days: DailySeriesPoint[] = [];
  let monthCount = 0;
  for (let i = 29; i >= 0; i--) {
    const d = addDays(todayDate, -i);
    const key = formatLocalDateKey(d);
    const count = dailyTotals.get(key) ?? 0;
    monthCount += count;
    last30Days.push({
      dateKey: key,
      label: `${d.getDate()}/${d.getMonth() + 1}`,
      count,
    });
  }

  const heatmapRaw: { dateKey: string; count: number }[] = [];
  let maxHeat = 0;
  for (let i = 83; i >= 0; i--) {
    const d = addDays(todayDate, -i);
    const key = formatLocalDateKey(d);
    const count = dailyTotals.get(key) ?? 0;
    if (count > maxHeat) maxHeat = count;
    heatmapRaw.push({ dateKey: key, count });
  }

  const heatmapDays: HeatmapDayPoint[] = heatmapRaw.map(({ dateKey, count }) => {
    if (count <= 0) return { dateKey, count, level: 0 };
    if (maxHeat <= 33) {
      return { dateKey, count, level: count >= 25 ? 4 : count >= 15 ? 3 : count >= 6 ? 2 : 1 };
    }
    const ratio = count / maxHeat;
    const level: 1 | 2 | 3 | 4 =
      ratio >= 0.75 ? 4 : ratio >= 0.5 ? 3 : ratio >= 0.25 ? 2 : 1;
    return { dateKey, count, level };
  });

  const { currentStreak, longestStreak } = computeStreaks(dailyTotals, todayKey);

  const athkarLookup = new Map(athkar.map((a) => [a.id, a.text]));
  const dhikrDistribution: DhikrDistributionItem[] = Array.from(dhikrTotals.entries())
    .sort((a, b) => b[1] - a[1])
    .slice(0, 6)
    .map(([dhikrId, count]) => ({
      dhikrId,
      text: athkarLookup.get(dhikrId) ?? 'ذكر مخصص',
      count,
      percentage: allTimeCount > 0 ? Math.round((count / allTimeCount) * 100) : 0,
    }));

  return {
    todayCount,
    weekCount,
    monthCount,
    allTimeCount,
    totalCycles,
    currentStreak,
    longestStreak,
    last7Days,
    last30Days,
    heatmapDays,
    dhikrDistribution,
  };
}

export interface CategoryWirdProgress {
  category: AthkarCategory;
  totalItems: number;
  completedItems: number;
  currentUnits: number;
  totalUnits: number;
  percent: number;
  nextIncompleteDhikrId: string | null;
}

export function computeCategoryWirdProgress(
  athkar: DhikrEntity[],
  logs: TasbihLogEntity[],
  category: AthkarCategory,
  todayKey: string = formatLocalDateKey()
): CategoryWirdProgress {
  const items = athkar
    .filter((a) => a.category === category)
    .sort((a, b) => a.sortOrder - b.sortOrder);

  if (items.length === 0) {
    return {
      category,
      totalItems: 0,
      completedItems: 0,
      currentUnits: 0,
      totalUnits: 0,
      percent: 0,
      nextIncompleteDhikrId: null,
    };
  }

  const todayMap = new Map<string, number>();
  for (const l of logs) {
    if (l.dateKey === todayKey) {
      todayMap.set(l.dhikrId, (todayMap.get(l.dhikrId) ?? 0) + l.count);
    }
  }

  let completedItems = 0;
  let currentUnits = 0;
  let totalUnits = 0;
  let nextIncompleteDhikrId: string | null = null;

  for (const item of items) {
    const target = Math.max(1, item.targetCount);
    const done = todayMap.get(item.id) ?? 0;
    totalUnits += target;
    currentUnits += Math.min(done, target);
    if (done >= target) {
      completedItems += 1;
    } else if (!nextIncompleteDhikrId) {
      nextIncompleteDhikrId = item.id;
    }
  }

  const percent = totalUnits > 0 ? Math.min(100, Math.round((currentUnits / totalUnits) * 100)) : 0;

  return {
    category,
    totalItems: items.length,
    completedItems,
    currentUnits,
    totalUnits,
    percent,
    nextIncompleteDhikrId: nextIncompleteDhikrId ?? items[0].id,
  };
}
