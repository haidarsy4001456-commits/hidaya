export type CounterDisplayMode = 'mechanical' | 'beads' | 'digital' | 'ring' | 'zen';

export type BeadMaterial = 'pearl' | 'amber' | 'emerald' | 'aqeeq' | 'obsidian' | 'wood';

export type AppThemeMode = 'dark_emerald' | 'ivory_light';

export type AthkarCategory =
  | 'morning'
  | 'evening'
  | 'after_prayer'
  | 'sleep'
  | 'wakeup'
  | 'general';

export type ReminderAlertMode = 'silent' | 'chime' | 'tts';

export type SalawatScheduleMode = 'interval' | 'fixed_times' | 'smart_random';

export type HapticStrength = 'off' | 'light' | 'medium' | 'strong';

export type RingFinish = 'emerald' | 'obsidian' | 'ivory';

export type NumeralStyle = 'western' | 'hindi';

export type NavRoute = 'home' | 'counter' | 'athkar' | 'reminders' | 'stats' | 'settings';

export interface DhikrEntity {
  id: string;
  text: string;
  virtue?: string;
  source: string;
  grade?: string;
  category: AthkarCategory;
  targetCount: number;
  isFavorite: boolean;
  isCustom: boolean;
  sortOrder: number;
  audioUrl?: string;
  createdAt: number;
}

export interface TasbihLogEntity {
  id: string;
  dhikrId: string;
  dateKey: string; // YYYY-MM-DD
  count: number;
  completedCycles: number;
  updatedAt: number;
}

export interface ReminderEntity {
  id: string;
  title: string;
  spokenText: string;
  timeHHMM: string; // 24h HH:mm
  daysOfWeek: number[]; // 0=Sun..6=Sat
  enabled: boolean;
  alertMode: ReminderAlertMode;
  audioUrl?: string;
  lastTriggeredDateKey?: string;
  createdAt: number;
}

export interface QuietHoursConfig {
  enabled: boolean;
  startHHMM: string;
  endHHMM: string;
  allowPrayersDuringQuietHours?: boolean;
}

export interface SalawatScheduleConfig {
  enabled: boolean;
  mode: SalawatScheduleMode;
  intervalMinutes: number; // 5, 15, 30, 60, 120, 180, 240
  fixedTimes: string[]; // HH:mm list
  randomMinMinutes: number;
  randomMaxMinutes: number;
  customAudioName?: string;
  customAudioDataUrl?: string; // local data URL saved offline (<=2MB)
  respectSilentMode: boolean;
}

export type PrayerSourceMode = 'offline' | 'online';

export type PrayerSyncStatus = 'idle' | 'syncing' | 'synced' | 'offline_fallback';

export interface PrayerSettingsConfig {
  cityId: string;
  asrHanafi: boolean;
  alertsEnabled: boolean;
  preAlertMinutes?: number; // 0 (at adhan), 5, 10, 15, 20, 30
  prayerAlertMode?: ReminderAlertMode;
  sourceMode?: PrayerSourceMode;
  lastSyncedAt?: number;
  customLat?: number | null;
  customLng?: number | null;
  customLocationLabel?: string | null;
  perPrayerEnabled: {
    fajr: boolean;
    dhuhr: boolean;
    asr: boolean;
    maghrib: boolean;
    isha: boolean;
  };
  dailyWirdLabel: string;
  dailyWirdPercent: number;
  dailyWirdSurahNumber?: number;
  dailyWirdSurahName?: string;
  dailyWirdCurrentAyah?: number;
  dailyWirdTotalAyahs?: number;
}

export interface AppPreferences {
  themeMode: AppThemeMode;
  counterDisplayMode: CounterDisplayMode;
  beadMaterial: BeadMaterial;
  activeDhikrId: string;
  sessionCount: number;
  volumeKeysEnabled: boolean;
  hapticEnabled: boolean;
  hapticStrength: HapticStrength;
  soundEnabled: boolean;
  autoAdvanceWird: boolean;
  ringFinish: RingFinish;
  dailyDhikrGoal: number;
  dailySalawatGoal: number;
  salawatReminderEnabled: boolean;
  salawatIntervalMinutes: number;
  salawatSchedule: SalawatScheduleConfig;
  quietHours: QuietHoursConfig;
  prayerSettings?: PrayerSettingsConfig;
  numeralStyle?: NumeralStyle;
  fridaySalawatEnabled?: boolean;
  updatedAt: number;
}

export interface BackupPayloadV2 {
  schemaVersion: 2;
  appId: 'com.hidaya.app';
  exportedAt: string;
  checksum: string;
  athkar: DhikrEntity[];
  logs: TasbihLogEntity[];
  reminders: ReminderEntity[];
  preferences: AppPreferences;
}

export interface BackupValidationResult {
  valid: boolean;
  migratedFromV1: boolean;
  errors: string[];
  payload?: BackupPayloadV2;
  summary?: {
    athkarCount: number;
    customAthkarCount: number;
    logsCount: number;
    totalTasbihCount: number;
    remindersCount: number;
  };
}
