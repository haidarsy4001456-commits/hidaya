import { describe, expect, it } from 'vitest';
import {
  buildBackupPayloadV2,
  computeBackupChecksum,
  mergeBackupData,
  validateAndParseBackup,
} from '../data/backupEngine';
import {
  DEFAULT_ATHKAR_SEED,
  DEFAULT_PREFERENCES,
  DEFAULT_REMINDERS_SEED,
} from '../data/seedAthkar';
import {
  computePrePrayerMinute,
  isQuietHoursActiveNow,
  isTimeInQuietHours,
  shouldSilenceForQuietHours,
} from './soundAndTts';
import { computeStatsSummary } from './statsEngine';
import type { TasbihLogEntity } from '../types/hidaya';

describe('HIDAYA Seed Integrity', () => {
  it('provides verified authentic athkar items with valid targets and unique IDs', () => {
    expect(DEFAULT_ATHKAR_SEED.length).toBeGreaterThanOrEqual(24);
    const ids = new Set<string>();
    for (const item of DEFAULT_ATHKAR_SEED) {
      expect(item.id.length).toBeGreaterThan(0);
      expect(ids.has(item.id)).toBe(false);
      ids.add(item.id);
      expect(item.text.trim().length).toBeGreaterThan(0);
      expect(item.source.trim().length).toBeGreaterThan(0);
      expect(item.targetCount).toBeGreaterThanOrEqual(1);
      expect(item.targetCount).toBeLessThanOrEqual(10000);
    }
    expect(DEFAULT_ATHKAR_SEED.filter((a) => a.category === 'morning').length).toBeGreaterThanOrEqual(5);
    expect(DEFAULT_ATHKAR_SEED.filter((a) => a.category === 'evening').length).toBeGreaterThanOrEqual(4);
    expect(DEFAULT_ATHKAR_SEED.filter((a) => a.category === 'after_prayer').length).toBeGreaterThanOrEqual(4);
  });
});

describe('Backup Schema v2 Engine & Validator', () => {
  const sampleLogs: TasbihLogEntity[] = [
    {
      id: 'tasbih-subhanallah_2026-12-26',
      dhikrId: 'tasbih-subhanallah',
      dateKey: '2026-12-26',
      count: 66,
      completedCycles: 2,
      updatedAt: 1700000000000,
    },
  ];

  it('builds and validates a canonical Schema v2 payload with checksum', () => {
    const payload = buildBackupPayloadV2(
      DEFAULT_ATHKAR_SEED,
      sampleLogs,
      DEFAULT_REMINDERS_SEED,
      DEFAULT_PREFERENCES
    );
    expect(payload.schemaVersion).toBe(2);
    expect(payload.appId).toBe('com.hidaya.app');
    expect(payload.checksum).toBe(
      computeBackupChecksum({
        athkar: DEFAULT_ATHKAR_SEED,
        logs: sampleLogs,
        reminders: DEFAULT_REMINDERS_SEED,
        preferences: DEFAULT_PREFERENCES,
      })
    );

    const result = validateAndParseBackup(JSON.stringify(payload));
    expect(result.valid).toBe(true);
    expect(result.migratedFromV1).toBe(false);
    expect(result.summary?.totalTasbihCount).toBe(66);
    expect(result.summary?.athkarCount).toBe(DEFAULT_ATHKAR_SEED.length);
  });

  it('migrates legacy v1 payloads into v2 automatically', () => {
    const v1Raw = JSON.stringify({
      schemaVersion: 1,
      athkar: DEFAULT_ATHKAR_SEED.slice(0, 2),
      logs: sampleLogs,
    });
    const res = validateAndParseBackup(v1Raw);
    expect(res.valid).toBe(true);
    expect(res.migratedFromV1).toBe(true);
    expect(res.payload?.schemaVersion).toBe(2);
  });

  it('rejects malformed JSON and tampered checksums', () => {
    expect(validateAndParseBackup('{not-json').valid).toBe(false);

    const payload = buildBackupPayloadV2(
      DEFAULT_ATHKAR_SEED,
      sampleLogs,
      DEFAULT_REMINDERS_SEED,
      DEFAULT_PREFERENCES
    );
    const tampered = { ...payload, checksum: 'fnv1a-deadbeef' };
    const res = validateAndParseBackup(JSON.stringify(tampered));
    expect(res.valid).toBe(false);
    expect(res.errors.some((e) => e.includes('Checksum'))).toBe(true);
  });

  it('rejects out-of-bounds targetCount values', () => {
    const bad = {
      schemaVersion: 2,
      appId: 'com.hidaya.app',
      athkar: [{ ...DEFAULT_ATHKAR_SEED[0], targetCount: 99999 }],
      logs: [],
      reminders: [],
      preferences: DEFAULT_PREFERENCES,
    };
    const res = validateAndParseBackup(JSON.stringify(bad));
    expect(res.valid).toBe(false);
  });

  it('merges backups without losing favorites or lowering counts', () => {
    const currentLogs: TasbihLogEntity[] = [
      { ...sampleLogs[0], count: 100, completedCycles: 3 },
    ];
    const incoming = buildBackupPayloadV2(
      [
        { ...DEFAULT_ATHKAR_SEED[0], isFavorite: true },
        {
          id: 'custom-1',
          text: 'اللهم اهدني',
          source: 'ذكر مخصص',
          category: 'general',
          targetCount: 10,
          isFavorite: true,
          isCustom: true,
          sortOrder: 99,
          createdAt: 1,
        },
      ],
      [
        { ...sampleLogs[0], count: 40, completedCycles: 1 },
        {
          id: 'tasbih-alhamdulillah_2026-12-26',
          dhikrId: 'tasbih-alhamdulillah',
          dateKey: '2026-12-26',
          count: 33,
          completedCycles: 1,
          updatedAt: 2,
        },
      ],
      [],
      DEFAULT_PREFERENCES
    );

    const merged = mergeBackupData(
      { athkar: DEFAULT_ATHKAR_SEED.slice(0, 1), logs: currentLogs, reminders: [] },
      incoming
    );
    expect(merged.athkar.some((a) => a.id === 'custom-1')).toBe(true);
    expect(merged.logs.find((l) => l.id === sampleLogs[0].id)?.count).toBe(100);
    expect(merged.logs.find((l) => l.id === 'tasbih-alhamdulillah_2026-12-26')?.count).toBe(33);
  });
});

describe('Quiet Hours Window Evaluation', () => {
  it('handles overnight quiet windows accurately (23:00 -> 05:00)', () => {
    const qh = { enabled: true, startHHMM: '23:00', endHHMM: '05:00' };
    expect(isTimeInQuietHours('23:30', qh)).toBe(true);
    expect(isTimeInQuietHours('02:15', qh)).toBe(true);
    expect(isTimeInQuietHours('05:00', qh)).toBe(false);
    expect(isTimeInQuietHours('12:00', qh)).toBe(false);
  });

  it('handles daytime quiet windows accurately (13:00 -> 15:00)', () => {
    const qh = { enabled: true, startHHMM: '13:00', endHHMM: '15:00' };
    expect(isTimeInQuietHours('14:00', qh)).toBe(true);
    expect(isTimeInQuietHours('15:00', qh)).toBe(false);
    expect(isTimeInQuietHours('12:59', qh)).toBe(false);
  });

  it('returns false when disabled', () => {
    const qh = { enabled: false, startHHMM: '00:00', endHHMM: '23:59' };
    expect(isTimeInQuietHours('12:00', qh)).toBe(false);
  });

  it('respects allowPrayersDuringQuietHours flag for prayer alerts', () => {
    const exempt = {
      enabled: true,
      startHHMM: '23:00',
      endHHMM: '05:00',
      allowPrayersDuringQuietHours: true,
    };
    expect(shouldSilenceForQuietHours('04:30', exempt, true)).toBe(false);
    expect(shouldSilenceForQuietHours('04:30', exempt, false)).toBe(true);

    const silenceAll = { ...exempt, allowPrayersDuringQuietHours: false };
    expect(shouldSilenceForQuietHours('04:30', silenceAll, true)).toBe(true);
    expect(shouldSilenceForQuietHours('12:00', silenceAll, true)).toBe(false);
  });

  it('evaluates active-now status accurately for a supplied clock time', () => {
    const qh = { enabled: true, startHHMM: '22:30', endHHMM: '05:30' };
    expect(isQuietHoursActiveNow(qh, new Date(2026, 11, 30, 23, 10))).toBe(true);
    expect(isQuietHoursActiveNow(qh, new Date(2026, 11, 30, 4, 59))).toBe(true);
    expect(isQuietHoursActiveNow(qh, new Date(2026, 11, 30, 11, 0))).toBe(false);
  });

  it('computes pre-prayer offset minutes with safe midnight wraparound', () => {
    expect(computePrePrayerMinute(305, 15)).toEqual({
      hhmm: '04:50',
      minutesSinceMidnight: 290,
    });
    expect(computePrePrayerMinute(5, 15)).toEqual({
      hhmm: '23:50',
      minutesSinceMidnight: 1430,
    });
    expect(computePrePrayerMinute(720, 0)).toEqual({
      hhmm: '12:00',
      minutesSinceMidnight: 720,
    });
  });
});

describe('Stats & Streak Engine', () => {
  it('computes totals, current streak, longest streak, and distribution', () => {
    const today = new Date(2026, 11, 26); // 2026-12-26
    const logs: TasbihLogEntity[] = [
      { id: 'a1', dhikrId: 'tasbih-subhanallah', dateKey: '2026-12-20', count: 33, completedCycles: 1, updatedAt: 1 },
      { id: 'a2', dhikrId: 'tasbih-subhanallah', dateKey: '2026-12-21', count: 33, completedCycles: 1, updatedAt: 1 },
      { id: 'a3', dhikrId: 'tasbih-subhanallah', dateKey: '2026-12-22', count: 33, completedCycles: 1, updatedAt: 1 },
      { id: 'a4', dhikrId: 'tasbih-alhamdulillah', dateKey: '2026-12-24', count: 33, completedCycles: 1, updatedAt: 1 },
      { id: 'a5', dhikrId: 'tasbih-alhamdulillah', dateKey: '2026-12-25', count: 66, completedCycles: 2, updatedAt: 1 },
      { id: 'a6', dhikrId: 'tasbih-allahuakbar', dateKey: '2026-12-26', count: 33, completedCycles: 1, updatedAt: 1 },
    ];
    const summary = computeStatsSummary(logs, DEFAULT_ATHKAR_SEED, today);
    expect(summary.todayCount).toBe(33);
    expect(summary.allTimeCount).toBe(231);
    expect(summary.totalCycles).toBe(7);
    expect(summary.currentStreak).toBe(3); // 24, 25, 26
    expect(summary.longestStreak).toBe(3);
    expect(summary.heatmapDays).toHaveLength(84);
    expect(summary.dhikrDistribution.length).toBeGreaterThanOrEqual(3);
  });
});

describe('Mechanical Default, Morning/Evening Progress & Salawat Schema v2', () => {
  it('uses beads (Misbaha) as the default mode with autoAdvanceWird enabled', () => {
    expect(DEFAULT_PREFERENCES.counterDisplayMode).toBe('beads');
    expect(DEFAULT_PREFERENCES.autoAdvanceWird).toBe(true);
    expect(DEFAULT_PREFERENCES.hapticStrength).toBe('medium');
    expect(DEFAULT_PREFERENCES.salawatSchedule.intervalMinutes).toBe(15);
  });

  it('computes independent Morning and Evening wird completion percentages', async () => {
    const { computeCategoryWirdProgress } = await import('./statsEngine');
    const morningItems = DEFAULT_ATHKAR_SEED.filter((a) => a.category === 'morning');
    const firstMorning = morningItems[0];
    const logs: TasbihLogEntity[] = [
      {
        id: `${firstMorning.id}_2026-12-26`,
        dhikrId: firstMorning.id,
        dateKey: '2026-12-26',
        count: firstMorning.targetCount,
        completedCycles: 1,
        updatedAt: 1,
      },
    ];
    const morningProg = computeCategoryWirdProgress(
      DEFAULT_ATHKAR_SEED,
      logs,
      'morning',
      '2026-12-26'
    );
    const eveningProg = computeCategoryWirdProgress(
      DEFAULT_ATHKAR_SEED,
      logs,
      'evening',
      '2026-12-26'
    );
    expect(morningProg.completedItems).toBe(1);
    expect(morningProg.percent).toBeGreaterThan(0);
    expect(morningProg.nextIncompleteDhikrId).not.toBe(firstMorning.id);
    expect(eveningProg.completedItems).toBe(0);
    expect(eveningProg.percent).toBe(0);
  });

  it('validates and sanitizes SalawatScheduleConfig inside Backup v2', () => {
    const customPrefs = {
      ...DEFAULT_PREFERENCES,
      counterDisplayMode: 'mechanical' as const,
      hapticStrength: 'strong' as const,
      autoAdvanceWird: true,
      salawatSchedule: {
        enabled: true,
        mode: 'fixed_times' as const,
        intervalMinutes: 30,
        fixedTimes: ['07:30', 'bad-time', '21:15', '07:30'],
        randomMinMinutes: 20,
        randomMaxMinutes: 60,
        customAudioName: 'my_salawat.mp3',
        customAudioDataUrl: 'data:audio/mpeg;base64,SUQz',
        respectSilentMode: true,
      },
    };
    const payload = buildBackupPayloadV2(
      DEFAULT_ATHKAR_SEED,
      [],
      DEFAULT_REMINDERS_SEED,
      customPrefs
    );
    const res = validateAndParseBackup(JSON.stringify(payload));
    expect(res.valid).toBe(true);
    const sched = res.payload?.preferences.salawatSchedule;
    expect(res.payload?.preferences.counterDisplayMode).toBe('mechanical');
    expect(res.payload?.preferences.hapticStrength).toBe('strong');
    expect(sched?.mode).toBe('fixed_times');
    expect(sched?.fixedTimes).toEqual(['07:30', '21:15']);
    expect(sched?.customAudioDataUrl).toBe('data:audio/mpeg;base64,SUQz');
  });

  it('reports audio playback lock safely as false when idle', async () => {
    const { isAudioPlaying } = await import('./soundAndTts');
    expect(isAudioPlaying()).toBe(false);
  });

  it('validates and clamps ringFinish, dailyDhikrGoal, and dailySalawatGoal in Backup v2', () => {
    const customPrefs = {
      ...DEFAULT_PREFERENCES,
      ringFinish: 'ivory' as const,
      dailyDhikrGoal: 50000,
      dailySalawatGoal: 2,
    };
    const payload = buildBackupPayloadV2(
      DEFAULT_ATHKAR_SEED,
      [],
      DEFAULT_REMINDERS_SEED,
      customPrefs
    );
    const res = validateAndParseBackup(JSON.stringify(payload));
    expect(res.valid).toBe(true);
    expect(res.payload?.preferences.ringFinish).toBe('ivory');
    expect(res.payload?.preferences.dailyDhikrGoal).toBe(10000);
    expect(res.payload?.preferences.dailySalawatGoal).toBe(10);
  });
});

describe('Offline Prayer Times, Qibla & Daily Ayah Engine', () => {
  it('provides 39 curated Arab and Islamic cities with Riyadh as default', async () => {
    const { ISLAMIC_CITIES, DEFAULT_CITY_ID, getCityById } = await import('../data/islamicCities');
    expect(ISLAMIC_CITIES.length).toBeGreaterThanOrEqual(38);
    expect(DEFAULT_CITY_ID).toBe('riyadh');
    expect(getCityById('non-existent-city').id).toBe('riyadh');
    expect(getCityById('cairo').countryAr).toBe('مصر');
    expect(getCityById('damascus').countryAr).toBe('سوريا');
  });

  it('computes accurate Qibla bearings for major Arab capitals', async () => {
    const { calculateQiblaBearing } = await import('./prayerEngine');
    const { getCityById } = await import('../data/islamicCities');

    // Riyadh faces West-Southwest (~244°)
    const riyadh = getCityById('riyadh');
    expect(calculateQiblaBearing(riyadh.lat, riyadh.lng)).toBeGreaterThanOrEqual(240);
    expect(calculateQiblaBearing(riyadh.lat, riyadh.lng)).toBeLessThanOrEqual(249);

    // Cairo faces Southeast (~136°)
    const cairo = getCityById('cairo');
    expect(calculateQiblaBearing(cairo.lat, cairo.lng)).toBeGreaterThanOrEqual(132);
    expect(calculateQiblaBearing(cairo.lat, cairo.lng)).toBeLessThanOrEqual(140);

    // Damascus faces South-Southeast (~164°)
    const damascus = getCityById('damascus');
    expect(calculateQiblaBearing(damascus.lat, damascus.lng)).toBeGreaterThanOrEqual(160);
    expect(calculateQiblaBearing(damascus.lat, damascus.lng)).toBeLessThanOrEqual(169);
  });

  it('orders daily prayers chronologically and delays Asr in Hanafi method', async () => {
    const { calculateDailyPrayerTimes } = await import('./prayerEngine');
    const { getCityById } = await import('../data/islamicCities');

    const city = getCityById('riyadh');
    const date = new Date(2026, 5, 21); // Summer solstice
    const shafi = calculateDailyPrayerTimes(city, date, undefined, false);
    const hanafi = calculateDailyPrayerTimes(city, date, undefined, true);

    const mins = shafi.prayers.map((p) => p.minutesSinceMidnight);
    expect(mins).toHaveLength(5);
    expect(mins[0]).toBeLessThan(shafi.sunriseMinutes);
    expect(shafi.sunriseMinutes).toBeLessThan(mins[1]);
    expect(mins[1]).toBeLessThan(mins[2]);
    expect(mins[2]).toBeLessThan(mins[3]);
    expect(mins[3]).toBeLessThan(mins[4]);

    // Hanafi Asr shadow factor 2 must be noticeably later than Shafi factor 1
    expect(hanafi.prayers[2].minutesSinceMidnight).toBeGreaterThan(shafi.prayers[2].minutesSinceMidnight);
  });

  it('rolls over computeNextPrayer to Fajr tomorrow after Isha', async () => {
    const { calculateDailyPrayerTimes, computeNextPrayer } = await import('./prayerEngine');
    const { getCityById } = await import('../data/islamicCities');

    const city = getCityById('riyadh');
    const date = new Date(2026, 11, 29, 23, 55, 0);
    const daily = calculateDailyPrayerTimes(city, date);
    const next = computeNextPrayer(daily, date);

    expect(next.next.key).toBe('fajr');
    expect(next.isTomorrow).toBe(true);
    expect(next.activeIndex).toBe(0);
    expect(next.remainingSeconds).toBeGreaterThan(0);
  });

  it('returns deterministic authentic daily ayahs offline', async () => {
    const { DAILY_AYAHS, getDailyAyah } = await import('../data/dailyAyahs');
    expect(DAILY_AYAHS.length).toBeGreaterThanOrEqual(10);
    const a1 = getDailyAyah(new Date(2026, 0, 1));
    const a2 = getDailyAyah(new Date(2026, 0, 1));
    expect(a1.text).toBe(a2.text);
    expect(a1.surahRef.length).toBeGreaterThan(0);
  });

  it('parses and validates AlAdhan online timings with safe offline fallback', async () => {
    const {
      parseTimeStringToMinutes,
      parseAlAdhanResponse,
      applyCachedTimingsToDaily,
      buildPrayerCacheKey,
    } = await import('./onlinePrayerSync');
    const { calculateDailyPrayerTimes } = await import('./prayerEngine');
    const { getCityById } = await import('../data/islamicCities');

    expect(parseTimeStringToMinutes('05:12 (AST)')).toBe(312);
    expect(parseTimeStringToMinutes('25:00')).toBeNull();
    expect(parseTimeStringToMinutes('bad')).toBeNull();

    const city = getCityById('riyadh');
    const date = new Date(2026, 11, 29);
    const meta = {
      dateKey: '2026-12-29',
      cityId: city.id,
      lat: city.lat,
      lng: city.lng,
      locationLabelAr: city.nameAr,
      methodId: city.method,
      asrHanafi: false,
    };

    const validJson = {
      data: {
        timings: {
          Fajr: '05:10',
          Sunrise: '06:34',
          Dhuhr: '11:55',
          Asr: '14:58',
          Maghrib: '17:16',
          Isha: '18:46',
        },
        meta: { timezone: 'Asia/Riyadh' },
      },
    };
    const parsed = parseAlAdhanResponse(validJson, meta);
    expect(parsed).not.toBeNull();
    expect(parsed?.prayersMinutes.dhuhr).toBe(11 * 60 + 55);

    const baseDaily = calculateDailyPrayerTimes(city, date);
    const key = buildPrayerCacheKey(meta.dateKey, city.lat, city.lng, city.method, false);
    const applied = applyCachedTimingsToDaily(baseDaily, parsed, key);
    expect(applied.isUsingOnline).toBe(true);
    expect(applied.daily.prayers[1].time24).toBe('11:55');

    // Mismatched cache key safely falls back to offline astronomical times
    const fallback = applyCachedTimingsToDaily(baseDaily, parsed, 'other-key');
    expect(fallback.isUsingOnline).toBe(false);
    expect(fallback.daily).toBe(baseDaily);

    // Non-chronological payload is rejected
    const badOrder = parseAlAdhanResponse(
      { data: { timings: { ...validJson.data.timings, Maghrib: '10:00' } } },
      meta
    );
    expect(badOrder).toBeNull();
  });
});

describe('Numeral Formatting (Arabic ١٢٣ / English 123)', () => {
  it('formats and normalizes digits accurately for both styles', async () => {
    const { formatDigits } = await import('./numerals');

    // Arabic digits (stored under legacy key 'hindi')
    expect(formatDigits(123, 'hindi')).toBe('١٢٣');
    expect(formatDigits('3:45 م · 65%', 'hindi')).toBe('٣:٤٥ م · ٦٥%');
    expect(formatDigits('2026-12-29', 'hindi')).toBe('٢٠٢٦-١٢-٢٩');

    // English digits (stored under legacy key 'western')
    expect(formatDigits(123, 'western')).toBe('123');
    expect(formatDigits('١٢٣', 'western')).toBe('123');
    expect(formatDigits('٣:٤٥ م · ٦٥%', 'western')).toBe('3:45 م · 65%');
  });
});

describe('Interactive Daily Wird & Quran Surahs Catalog', () => {
  it('contains all 114 surahs totaling 6,236 ayahs and calculates progress accurately', async () => {
    const { QURAN_SURAHS, computeWirdProgress } = await import('../data/quranSurahs');
    expect(QURAN_SURAHS).toHaveLength(114);
    const totalAyahs = QURAN_SURAHS.reduce((sum, s) => sum + s.totalAyahs, 0);
    expect(totalAyahs).toBe(6236);

    const kahf15 = computeWirdProgress(18, 15);
    expect(kahf15.surah.nameAr).toBe('الكهف');
    expect(kahf15.percent).toBe(14);
    expect(kahf15.label).toBe('سورة الكهف - آية 15');

    const fatihaFull = computeWirdProgress(1, 999);
    expect(fatihaFull.clampedAyah).toBe(7);
    expect(fatihaFull.percent).toBe(100);
  });
});
