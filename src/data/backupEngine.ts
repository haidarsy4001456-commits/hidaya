import type {
  AppPreferences,
  AthkarCategory,
  BackupPayloadV2,
  BackupValidationResult,
  BeadMaterial,
  CounterDisplayMode,
  DhikrEntity,
  ReminderAlertMode,
  ReminderEntity,
  TasbihLogEntity,
} from '../types/hidaya';
import { DEFAULT_PREFERENCES } from './seedAthkar';

const VALID_MODES: CounterDisplayMode[] = ['beads', 'ring', 'digital', 'mechanical', 'zen'];
const VALID_MATERIALS: BeadMaterial[] = ['pearl', 'amber', 'emerald', 'aqeeq', 'obsidian', 'wood'];
const VALID_CATEGORIES: AthkarCategory[] = [
  'morning',
  'evening',
  'after_prayer',
  'sleep',
  'wakeup',
  'general',
];
const VALID_ALERT_MODES: ReminderAlertMode[] = ['silent', 'chime', 'tts'];
const TIME_REGEX = /^([01]\d|2[0-3]):([0-5]\d)$/;
const DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;

/**
 * Deterministic FNV-1a checksum over canonical JSON data payload.
 */
export function computeBackupChecksum(data: {
  athkar: DhikrEntity[];
  logs: TasbihLogEntity[];
  reminders: ReminderEntity[];
  preferences: AppPreferences;
}): string {
  const input = JSON.stringify({
    a: data.athkar.length,
    l: data.logs.length,
    r: data.reminders.length,
    t: data.logs.reduce((acc, item) => acc + (Number(item.count) || 0), 0),
    m: data.preferences.counterDisplayMode,
    b: data.preferences.beadMaterial,
  });
  let hash = 0x811c9dc5;
  for (let i = 0; i < input.length; i++) {
    hash ^= input.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return `fnv1a-${(hash >>> 0).toString(16).padStart(8, '0')}`;
}

export function buildBackupPayloadV2(
  athkar: DhikrEntity[],
  logs: TasbihLogEntity[],
  reminders: ReminderEntity[],
  preferences: AppPreferences
): BackupPayloadV2 {
  const payload = { athkar, logs, reminders, preferences };
  return {
    schemaVersion: 2,
    appId: 'com.hidaya.app',
    exportedAt: new Date().toISOString(),
    checksum: computeBackupChecksum(payload),
    ...payload,
  };
}

export function validateAndParseBackup(rawJson: string): BackupValidationResult {
  const errors: string[] = [];
  let parsed: unknown;

  try {
    parsed = JSON.parse(rawJson);
  } catch {
    return {
      valid: false,
      migratedFromV1: false,
      errors: ['صيغة الملف غير صالحة (تعذر قراءة JSON).'],
    };
  }

  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    return {
      valid: false,
      migratedFromV1: false,
      errors: ['بنية النسخة الاحتياطية غير صحيحة؛ يجب أن يكون الملف كائن JSON.'],
    };
  }

  const root = parsed as Record<string, unknown>;
  const version = root.schemaVersion;
  let migratedFromV1 = false;

  if (version === 1) {
    migratedFromV1 = true;
  } else if (version !== 2) {
    errors.push(`إصدار المخطط غير مدعوم (${String(version ?? 'غير محدد')}). الإصدارات المدعومة: 1 و2.`);
  }

  if (root.appId !== undefined && root.appId !== 'com.hidaya.app') {
    errors.push(`معرّف التطبيق غير متطابق (${String(root.appId)}).`);
  }

  // Validate Athkar array
  const athkarOut: DhikrEntity[] = [];
  if (!Array.isArray(root.athkar)) {
    errors.push('قائمة الأذكار (athkar) مفقودة أو غير صالحة.');
  } else {
    root.athkar.forEach((rawItem, idx) => {
      if (!rawItem || typeof rawItem !== 'object') {
        errors.push(`عنصر الذكر رقم ${idx + 1} غير صالح.`);
        return;
      }
      const d = rawItem as Record<string, unknown>;
      const id = typeof d.id === 'string' && d.id.trim().length > 0 ? d.id.trim() : '';
      const text = typeof d.text === 'string' && d.text.trim().length > 0 ? d.text.trim() : '';
      const targetCount = Number(d.targetCount);
      const category = String(d.category ?? 'general') as AthkarCategory;

      if (!id || !text) {
        errors.push(`الذكر رقم ${idx + 1} يفتقد المعرّف أو النص.`);
        return;
      }
      if (!Number.isFinite(targetCount) || targetCount < 1 || targetCount > 10000) {
        errors.push(`هدف التكرار للذكر "${text.slice(0, 18)}" خارج النطاق المسموح (1-10000).`);
        return;
      }
      if (!VALID_CATEGORIES.includes(category)) {
        errors.push(`تصنيف غير معروف للذكر رقم ${idx + 1}.`);
        return;
      }

      athkarOut.push({
        id,
        text,
        virtue: typeof d.virtue === 'string' ? d.virtue : undefined,
        source: typeof d.source === 'string' && d.source.trim() ? d.source.trim() : 'ذكر مخصص',
        grade: typeof d.grade === 'string' ? d.grade : undefined,
        category,
        targetCount: Math.round(targetCount),
        isFavorite: Boolean(d.isFavorite),
        isCustom: Boolean(d.isCustom),
        sortOrder: Number.isFinite(Number(d.sortOrder)) ? Number(d.sortOrder) : idx + 1,
        audioUrl: typeof d.audioUrl === 'string' ? d.audioUrl : undefined,
        createdAt: Number.isFinite(Number(d.createdAt)) ? Number(d.createdAt) : Date.now(),
      });
    });
  }

  // Validate Logs array
  const logsOut: TasbihLogEntity[] = [];
  if (!Array.isArray(root.logs)) {
    errors.push('سجل التسبيحات (logs) مفقود أو غير صالح.');
  } else {
    root.logs.forEach((rawItem, idx) => {
      if (!rawItem || typeof rawItem !== 'object') {
        errors.push(`سجل التسبيح رقم ${idx + 1} غير صالح.`);
        return;
      }
      const l = rawItem as Record<string, unknown>;
      const id = typeof l.id === 'string' && l.id.trim() ? l.id.trim() : '';
      const dhikrId = typeof l.dhikrId === 'string' && l.dhikrId.trim() ? l.dhikrId.trim() : '';
      const dateKey = typeof l.dateKey === 'string' ? l.dateKey : '';
      const count = Number(l.count);
      const completedCycles = Number(l.completedCycles ?? 0);

      if (!id || !dhikrId || !DATE_REGEX.test(dateKey)) {
        errors.push(`سجل التسبيح رقم ${idx + 1} يحتوي تاريخاً أو معرّفاً غير صالح.`);
        return;
      }
      if (!Number.isFinite(count) || count < 0 || count > 1000000) {
        errors.push(`قيمة العدد في السجل رقم ${idx + 1} غير صالحة.`);
        return;
      }

      logsOut.push({
        id,
        dhikrId,
        dateKey,
        count: Math.round(count),
        completedCycles: Number.isFinite(completedCycles) && completedCycles >= 0 ? Math.round(completedCycles) : 0,
        updatedAt: Number.isFinite(Number(l.updatedAt)) ? Number(l.updatedAt) : Date.now(),
      });
    });
  }

  // Validate Reminders array
  const remindersOut: ReminderEntity[] = [];
  if (!Array.isArray(root.reminders)) {
    if (!migratedFromV1) {
      errors.push('قائمة التذكيرات (reminders) مفقودة أو غير صالحة.');
    }
  } else {
    root.reminders.forEach((rawItem, idx) => {
      if (!rawItem || typeof rawItem !== 'object') {
        errors.push(`التذكير رقم ${idx + 1} غير صالح.`);
        return;
      }
      const r = rawItem as Record<string, unknown>;
      const id = typeof r.id === 'string' && r.id.trim() ? r.id.trim() : '';
      const title = typeof r.title === 'string' && r.title.trim() ? r.title.trim() : '';
      const timeHHMM = typeof r.timeHHMM === 'string' ? r.timeHHMM : '';
      const alertMode = String(r.alertMode ?? 'chime') as ReminderAlertMode;
      const days = Array.isArray(r.daysOfWeek)
        ? r.daysOfWeek.map(Number).filter((d) => Number.isInteger(d) && d >= 0 && d <= 6)
        : [0, 1, 2, 3, 4, 5, 6];

      if (!id || !title || !TIME_REGEX.test(timeHHMM)) {
        errors.push(`التذكير رقم ${idx + 1} يحتوي وقتاً أو عنواناً غير صالح.`);
        return;
      }
      if (!VALID_ALERT_MODES.includes(alertMode)) {
        errors.push(`وضع التنبيه للتذكير "${title}" غير صالح.`);
        return;
      }

      remindersOut.push({
        id,
        title,
        spokenText: typeof r.spokenText === 'string' ? r.spokenText : title,
        timeHHMM,
        daysOfWeek: days.length > 0 ? Array.from(new Set(days)).sort() : [0, 1, 2, 3, 4, 5, 6],
        enabled: Boolean(r.enabled),
        alertMode,
        audioUrl: typeof r.audioUrl === 'string' ? r.audioUrl : undefined,
        lastTriggeredDateKey: typeof r.lastTriggeredDateKey === 'string' ? r.lastTriggeredDateKey : undefined,
        createdAt: Number.isFinite(Number(r.createdAt)) ? Number(r.createdAt) : Date.now(),
      });
    });
  }

  // Validate Preferences
  const rawPrefs = (root.preferences && typeof root.preferences === 'object'
    ? root.preferences
    : {}) as Record<string, unknown>;
  const rawQuiet = (rawPrefs.quietHours && typeof rawPrefs.quietHours === 'object'
    ? rawPrefs.quietHours
    : {}) as Record<string, unknown>;

  const prefsOut: AppPreferences = {
    themeMode:
      rawPrefs.themeMode === 'ivory_light' || rawPrefs.themeMode === 'dark_emerald'
        ? rawPrefs.themeMode
        : DEFAULT_PREFERENCES.themeMode,
    counterDisplayMode: VALID_MODES.includes(rawPrefs.counterDisplayMode as CounterDisplayMode)
      ? (rawPrefs.counterDisplayMode as CounterDisplayMode)
      : DEFAULT_PREFERENCES.counterDisplayMode,
    beadMaterial: VALID_MATERIALS.includes(rawPrefs.beadMaterial as BeadMaterial)
      ? (rawPrefs.beadMaterial as BeadMaterial)
      : DEFAULT_PREFERENCES.beadMaterial,
    activeDhikrId:
      typeof rawPrefs.activeDhikrId === 'string' && rawPrefs.activeDhikrId.trim()
        ? rawPrefs.activeDhikrId.trim()
        : athkarOut[0]?.id ?? DEFAULT_PREFERENCES.activeDhikrId,
    sessionCount:
      Number.isFinite(Number(rawPrefs.sessionCount)) && Number(rawPrefs.sessionCount) >= 0
        ? Math.round(Number(rawPrefs.sessionCount))
        : 0,
    volumeKeysEnabled:
      typeof rawPrefs.volumeKeysEnabled === 'boolean'
        ? rawPrefs.volumeKeysEnabled
        : DEFAULT_PREFERENCES.volumeKeysEnabled,
    hapticEnabled:
      typeof rawPrefs.hapticEnabled === 'boolean'
        ? rawPrefs.hapticEnabled
        : DEFAULT_PREFERENCES.hapticEnabled,
    hapticStrength:
      rawPrefs.hapticStrength === 'off' ||
      rawPrefs.hapticStrength === 'light' ||
      rawPrefs.hapticStrength === 'medium' ||
      rawPrefs.hapticStrength === 'strong'
        ? rawPrefs.hapticStrength
        : DEFAULT_PREFERENCES.hapticStrength,
    soundEnabled:
      typeof rawPrefs.soundEnabled === 'boolean'
        ? rawPrefs.soundEnabled
        : DEFAULT_PREFERENCES.soundEnabled,
    autoAdvanceWird:
      typeof rawPrefs.autoAdvanceWird === 'boolean'
        ? rawPrefs.autoAdvanceWird
        : DEFAULT_PREFERENCES.autoAdvanceWird,
    ringFinish:
      rawPrefs.ringFinish === 'emerald' ||
      rawPrefs.ringFinish === 'obsidian' ||
      rawPrefs.ringFinish === 'ivory'
        ? rawPrefs.ringFinish
        : DEFAULT_PREFERENCES.ringFinish,
    dailyDhikrGoal:
      Number.isFinite(Number(rawPrefs.dailyDhikrGoal))
        ? Math.max(10, Math.min(10000, Math.round(Number(rawPrefs.dailyDhikrGoal))))
        : DEFAULT_PREFERENCES.dailyDhikrGoal,
    dailySalawatGoal:
      Number.isFinite(Number(rawPrefs.dailySalawatGoal))
        ? Math.max(10, Math.min(10000, Math.round(Number(rawPrefs.dailySalawatGoal))))
        : DEFAULT_PREFERENCES.dailySalawatGoal,
    salawatReminderEnabled:
      typeof rawPrefs.salawatReminderEnabled === 'boolean'
        ? rawPrefs.salawatReminderEnabled
        : DEFAULT_PREFERENCES.salawatReminderEnabled,
    salawatIntervalMinutes:
      Number.isFinite(Number(rawPrefs.salawatIntervalMinutes)) &&
      Number(rawPrefs.salawatIntervalMinutes) >= 1 &&
      Number(rawPrefs.salawatIntervalMinutes) <= 240
        ? Math.round(Number(rawPrefs.salawatIntervalMinutes))
        : DEFAULT_PREFERENCES.salawatIntervalMinutes,
    salawatSchedule: (() => {
      const rs = (rawPrefs.salawatSchedule && typeof rawPrefs.salawatSchedule === 'object'
        ? rawPrefs.salawatSchedule
        : {}) as Record<string, unknown>;
      const validFixed = Array.isArray(rs.fixedTimes)
        ? rs.fixedTimes.filter((t): t is string => typeof t === 'string' && TIME_REGEX.test(t))
        : DEFAULT_PREFERENCES.salawatSchedule.fixedTimes;
      return {
        enabled:
          typeof rs.enabled === 'boolean'
            ? rs.enabled
            : DEFAULT_PREFERENCES.salawatSchedule.enabled,
        mode:
          rs.mode === 'interval' || rs.mode === 'fixed_times' || rs.mode === 'smart_random'
            ? rs.mode
            : DEFAULT_PREFERENCES.salawatSchedule.mode,
        intervalMinutes:
          Number.isFinite(Number(rs.intervalMinutes)) &&
          [5, 15, 30, 60, 120, 180, 240].includes(Number(rs.intervalMinutes))
            ? Number(rs.intervalMinutes)
            : DEFAULT_PREFERENCES.salawatSchedule.intervalMinutes,
        fixedTimes: Array.from(new Set(validFixed)).sort(),
        randomMinMinutes:
          Number.isFinite(Number(rs.randomMinMinutes)) && Number(rs.randomMinMinutes) >= 5
            ? Math.min(180, Math.round(Number(rs.randomMinMinutes)))
            : DEFAULT_PREFERENCES.salawatSchedule.randomMinMinutes,
        randomMaxMinutes:
          Number.isFinite(Number(rs.randomMaxMinutes)) && Number(rs.randomMaxMinutes) >= 10
            ? Math.min(240, Math.round(Number(rs.randomMaxMinutes)))
            : DEFAULT_PREFERENCES.salawatSchedule.randomMaxMinutes,
        customAudioName:
          typeof rs.customAudioName === 'string' ? rs.customAudioName : undefined,
        customAudioDataUrl:
          typeof rs.customAudioDataUrl === 'string' &&
          rs.customAudioDataUrl.startsWith('data:audio/')
            ? rs.customAudioDataUrl
            : undefined,
        respectSilentMode:
          typeof rs.respectSilentMode === 'boolean'
            ? rs.respectSilentMode
            : DEFAULT_PREFERENCES.salawatSchedule.respectSilentMode,
      };
    })(),
    quietHours: {
      enabled:
        typeof rawQuiet.enabled === 'boolean'
          ? rawQuiet.enabled
          : DEFAULT_PREFERENCES.quietHours.enabled,
      startHHMM:
        typeof rawQuiet.startHHMM === 'string' && TIME_REGEX.test(rawQuiet.startHHMM)
          ? rawQuiet.startHHMM
          : DEFAULT_PREFERENCES.quietHours.startHHMM,
      endHHMM:
        typeof rawQuiet.endHHMM === 'string' && TIME_REGEX.test(rawQuiet.endHHMM)
          ? rawQuiet.endHHMM
          : DEFAULT_PREFERENCES.quietHours.endHHMM,
    },
    updatedAt: Date.now(),
  };

  // Verify checksum on v2 files
  if (version === 2 && typeof root.checksum === 'string' && root.checksum.length > 0 && errors.length === 0) {
    const expected = computeBackupChecksum({
      athkar: athkarOut,
      logs: logsOut,
      reminders: remindersOut,
      preferences: prefsOut,
    });
    if (root.checksum !== expected) {
      errors.push('فشل التحقق من سلامة الملف (Checksum غير متطابق — ربما تم تعديل الملف يدوياً).');
    }
  }

  if (errors.length > 0) {
    return { valid: false, migratedFromV1, errors };
  }

  const finalPayload = buildBackupPayloadV2(athkarOut, logsOut, remindersOut, prefsOut);
  return {
    valid: true,
    migratedFromV1,
    errors: [],
    payload: finalPayload,
    summary: {
      athkarCount: athkarOut.length,
      customAthkarCount: athkarOut.filter((a) => a.isCustom).length,
      logsCount: logsOut.length,
      totalTasbihCount: logsOut.reduce((sum, l) => sum + l.count, 0),
      remindersCount: remindersOut.length,
    },
  };
}

export function mergeBackupData(
  current: {
    athkar: DhikrEntity[];
    logs: TasbihLogEntity[];
    reminders: ReminderEntity[];
  },
  incoming: BackupPayloadV2
): {
  athkar: DhikrEntity[];
  logs: TasbihLogEntity[];
  reminders: ReminderEntity[];
} {
  const athkarMap = new Map(current.athkar.map((a) => [a.id, a]));
  for (const item of incoming.athkar) {
    if (!athkarMap.has(item.id)) {
      athkarMap.set(item.id, item);
    } else if (item.isFavorite) {
      athkarMap.set(item.id, { ...athkarMap.get(item.id)!, isFavorite: true });
    }
  }

  const logsMap = new Map(current.logs.map((l) => [l.id, l]));
  for (const item of incoming.logs) {
    const prev = logsMap.get(item.id);
    if (!prev || item.count > prev.count) {
      logsMap.set(item.id, item);
    }
  }

  const remMap = new Map(current.reminders.map((r) => [r.id, r]));
  for (const item of incoming.reminders) {
    if (!remMap.has(item.id)) remMap.set(item.id, item);
  }

  return {
    athkar: Array.from(athkarMap.values()).sort((a, b) => a.sortOrder - b.sortOrder),
    logs: Array.from(logsMap.values()),
    reminders: Array.from(remMap.values()),
  };
}
