import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import type {
  AppPreferences,
  AppThemeMode,
  AthkarCategory,
  BackupPayloadV2,
  BackupValidationResult,
  BeadMaterial,
  CounterDisplayMode,
  DhikrEntity,
  NavRoute,
  PrayerSettingsConfig,
  PrayerSyncStatus,
  QuietHoursConfig,
  ReminderAlertMode,
  ReminderEntity,
  TasbihLogEntity,
} from '../types/hidaya';
import {
  DEFAULT_ATHKAR_SEED,
  DEFAULT_PREFERENCES,
  SALAWAT_AUDIO_URL,
} from '../data/seedAthkar';
import { hidayaDb } from '../data/hidayaDatabase';
import {
  buildBackupPayloadV2,
  mergeBackupData,
  validateAndParseBackup,
} from '../data/backupEngine';
import {
  computePrePrayerMinute,
  formatLocalDateKey,
  isTimeInQuietHours,
  playAudioClip,
  playCycleCompleteChime,
  playSalawatWithFallback,
  playTapClickSound,
  previewReminderAlert,
  shouldSilenceForQuietHours,
  speakArabicText,
  stopActiveAudio,
  triggerHaptic,
} from '../services/soundAndTts';
import {
  computeCategoryWirdProgress,
  computeStatsSummary,
  type CategoryWirdProgress,
  type StatsSummary,
} from '../services/statsEngine';
import type { SalawatScheduleConfig } from '../types/hidaya';
import { getCityById } from '../data/islamicCities';
import { calculateDailyPrayerTimes } from '../services/prayerEngine';
import {
  applyCachedTimingsToDaily,
  buildPrayerCacheKey,
  fetchOnlinePrayerTimes,
  loadCachedOnlineTimings,
  type CachedOnlineTimings,
} from '../services/onlinePrayerSync';
import { formatDigits } from '../services/numerals';

function sendSystemNotification(
  title: string,
  body: string,
  tag: string,
  silent = false
): void {
  if (typeof Notification === 'undefined' || Notification.permission !== 'granted') return;
  const options: NotificationOptions = {
    body,
    icon: '/pwa-192x192.png',
    badge: '/pwa-192x192.png',
    dir: 'rtl',
    lang: 'ar',
    tag,
    silent,
  };

  if (typeof navigator !== 'undefined' && 'serviceWorker' in navigator) {
    navigator.serviceWorker.ready
      .then((registration) => registration.showNotification(title, options))
      .catch(() => {
        try {
          new Notification(title, options);
        } catch {
          // Ignore browser notification restrictions
        }
      });
    return;
  }

  try {
    new Notification(title, options);
  } catch {
    // Ignore browser notification restrictions
  }
}

export interface DhikrDraft {
  text: string;
  virtue?: string;
  source?: string;
  grade?: string;
  category: AthkarCategory;
  targetCount: number;
}

export interface ReminderDraft {
  title: string;
  spokenText: string;
  timeHHMM: string;
  daysOfWeek: number[];
  enabled: boolean;
  alertMode: ReminderAlertMode;
}

interface ToastState {
  id: number;
  message: string;
  tone: 'info' | 'success' | 'warning';
}

interface AppContextValue {
  isReady: boolean;
  activeRoute: NavRoute;
  setActiveRoute: (route: NavRoute) => void;
  settingsOpen: boolean;
  setSettingsOpen: (open: boolean) => void;
  menuOpen: boolean;
  setMenuOpen: (open: boolean) => void;
  prayerModalOpen: boolean;
  prayerModalTab: 'prayers' | 'qibla' | 'cities';
  openPrayerModal: (tab?: 'prayers' | 'qibla' | 'cities') => void;
  closePrayerModal: () => void;
  dailyWirdOpen: boolean;
  setDailyWirdOpen: (open: boolean) => void;
  athkar: DhikrEntity[];
  logs: TasbihLogEntity[];
  reminders: ReminderEntity[];
  preferences: AppPreferences;
  activeDhikr: DhikrEntity;
  todayActiveCount: number;
  todayTotalCount: number;
  salawatTotalCount: number;
  prayerSyncStatus: PrayerSyncStatus;
  onlinePrayerCache: CachedOnlineTimings | null;
  stats: StatsSummary;
  morningProgress: CategoryWirdProgress;
  eveningProgress: CategoryWirdProgress;
  cycleJustCompleted: number;
  isPlayingAudio: boolean;
  salawatPromptOpen: boolean;
  acknowledgeSalawat: () => void;
  snoozeSalawat15m: () => void;
  dismissSalawatPrompt: () => void;
  toast: ToastState | null;
  dismissToast: () => void;
  showToast: (message: string, tone?: ToastState['tone']) => void;
  // Counter actions
  incrementCounter: (mechanical?: boolean) => void;
  decrementCounter: () => void;
  resetCurrentCounter: () => void;
  selectDhikr: (dhikrId: string, navigateToCounter?: boolean) => void;
  nextDhikr: () => void;
  updateActiveTarget: (targetCount: number) => void;
  playDhikrAudio: (dhikr?: DhikrEntity) => void;
  playSalawatAudioNow: () => void;
  stopDhikrAudio: () => void;
  setDisplayMode: (mode: CounterDisplayMode) => void;
  setBeadMaterial: (material: BeadMaterial) => void;
  setThemeMode: (mode: AppThemeMode) => void;
  toggleTheme: () => void;
  updatePreferences: (patch: Partial<AppPreferences>) => void;
  updateSalawatSchedule: (patch: Partial<SalawatScheduleConfig>) => void;
  updateQuietHours: (patch: Partial<QuietHoursConfig>) => void;
  updatePrayerSettings: (patch: Partial<PrayerSettingsConfig>) => void;
  syncPrayerTimesNow: (overridePatch?: Partial<PrayerSettingsConfig>) => Promise<boolean>;
  // Athkar actions
  toggleFavorite: (id: string) => void;
  addCustomDhikr: (draft: DhikrDraft) => { ok: boolean; error?: string };
  updateCustomDhikr: (id: string, draft: DhikrDraft) => { ok: boolean; error?: string };
  deleteCustomDhikr: (id: string) => void;
  // Reminder actions
  addReminder: (draft: ReminderDraft) => { ok: boolean; error?: string };
  updateReminder: (id: string, patch: Partial<ReminderEntity>) => void;
  deleteReminder: (id: string) => void;
  toggleReminder: (id: string) => void;
  // Backup actions
  exportBackupJson: () => void;
  validateBackup: (rawJson: string) => BackupValidationResult;
  applyBackup: (payload: BackupPayloadV2, strategy: 'merge' | 'replace') => Promise<void>;
}

const AppContext = createContext<AppContextValue | null>(null);

function makeId(prefix: string): string {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 7)}`;
}

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [isReady, setIsReady] = useState(false);
  const [activeRoute, setActiveRoute] = useState<NavRoute>('home');
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [prayerModalOpen, setPrayerModalOpen] = useState(false);
  const [prayerModalTab, setPrayerModalTab] = useState<'prayers' | 'qibla' | 'cities'>('prayers');
  const [dailyWirdOpen, setDailyWirdOpen] = useState(false);

  const openPrayerModal = useCallback((tab: 'prayers' | 'qibla' | 'cities' = 'prayers') => {
    setPrayerModalTab(tab);
    setPrayerModalOpen(true);
    setActiveRoute('home');
  }, []);

  const closePrayerModal = useCallback(() => {
    setPrayerModalOpen(false);
  }, []);
  const [athkar, setAthkar] = useState<DhikrEntity[]>(DEFAULT_ATHKAR_SEED);
  const [logs, setLogs] = useState<TasbihLogEntity[]>([]);
  const [reminders, setReminders] = useState<ReminderEntity[]>([]);
  const [preferences, setPreferences] = useState<AppPreferences>(DEFAULT_PREFERENCES);
  const [cycleJustCompleted, setCycleJustCompleted] = useState(0);
  const [isPlayingAudio, setIsPlayingAudio] = useState(false);
  const [salawatPromptOpen, setSalawatPromptOpen] = useState(false);
  const [toast, setToast] = useState<ToastState | null>(null);
  const snoozeTimerRef = useRef<number | null>(null);
  const lastFixedTriggerRef = useRef<string>('');
  const lastPrayerAlertRef = useRef<string>('');
  const lastPrePrayerAlertRef = useRef<string>('');
  const [prayerSyncStatus, setPrayerSyncStatus] = useState<PrayerSyncStatus>('idle');
  const [onlinePrayerCache, setOnlinePrayerCache] = useState<CachedOnlineTimings | null>(null);

  const toastTimerRef = useRef<number | null>(null);
  const pendingPrefsRef = useRef<AppPreferences | null>(null);
  const prefsWriteTimerRef = useRef<number | null>(null);
  const pendingLogRef = useRef<TasbihLogEntity | null>(null);
  const logWriteTimerRef = useRef<number | null>(null);

  const flushPendingWrites = useCallback(() => {
    if (prefsWriteTimerRef.current !== null) {
      window.clearTimeout(prefsWriteTimerRef.current);
      prefsWriteTimerRef.current = null;
    }
    if (pendingPrefsRef.current) {
      const toSave = pendingPrefsRef.current;
      pendingPrefsRef.current = null;
      hidayaDb.savePreferences(toSave);
    }
    if (logWriteTimerRef.current !== null) {
      window.clearTimeout(logWriteTimerRef.current);
      logWriteTimerRef.current = null;
    }
    if (pendingLogRef.current) {
      const toSave = pendingLogRef.current;
      pendingLogRef.current = null;
      void hidayaDb.upsertLog(toSave);
    }
  }, []);

  useEffect(() => {
    const onHidden = () => {
      if (document.visibilityState === 'hidden') flushPendingWrites();
    };
    window.addEventListener('pagehide', flushPendingWrites);
    document.addEventListener('visibilitychange', onHidden);
    return () => {
      window.removeEventListener('pagehide', flushPendingWrites);
      document.removeEventListener('visibilitychange', onHidden);
      flushPendingWrites();
    };
  }, [flushPendingWrites]);
  const logsRef = useRef<TasbihLogEntity[]>([]);
  const prefsRef = useRef<AppPreferences>(DEFAULT_PREFERENCES);
  const athkarRef = useRef<DhikrEntity[]>(DEFAULT_ATHKAR_SEED);
  const remindersRef = useRef<ReminderEntity[]>([]);

  logsRef.current = logs;
  prefsRef.current = preferences;
  athkarRef.current = athkar;
  remindersRef.current = reminders;

  const showToast = useCallback((message: string, tone: ToastState['tone'] = 'info') => {
    if (toastTimerRef.current) {
      window.clearTimeout(toastTimerRef.current);
    }
    setToast({ id: Date.now(), message, tone });
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
    }, 3200);
  }, []);

  const dismissToast = useCallback(() => {
    if (toastTimerRef.current) {
      window.clearTimeout(toastTimerRef.current);
    }
    setToast(null);
  }, []);

  // Load initial data from IndexedDB / localStorage
  useEffect(() => {
    let mounted = true;
    hidayaDb
      .loadAll()
      .then((data) => {
        if (!mounted) return;
        setAthkar(data.athkar);
        setLogs(data.logs);
        setReminders(data.reminders);
        setPreferences(data.preferences);
        setIsReady(true);
      })
      .catch(() => {
        if (mounted) setIsReady(true);
      });
    return () => {
      mounted = false;
    };
  }, []);

  // Force Arabic RTL and sync Dark Emerald / Ivory Light class
  useEffect(() => {
    const root = document.documentElement;
    root.lang = 'ar';
    root.dir = 'rtl';
    if (preferences.themeMode === 'dark_emerald') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute(
        'content',
        preferences.themeMode === 'dark_emerald' ? '#0A1F18' : '#F7F6F0'
      );
    }
  }, [preferences.themeMode]);

  const persistPreferences = useCallback((next: AppPreferences) => {
    setPreferences(next);
    pendingPrefsRef.current = next;
    if (prefsWriteTimerRef.current === null) {
      prefsWriteTimerRef.current = window.setTimeout(() => {
        prefsWriteTimerRef.current = null;
        if (pendingPrefsRef.current) {
          const toSave = pendingPrefsRef.current;
          pendingPrefsRef.current = null;
          hidayaDb.savePreferences(toSave);
        }
      }, 140);
    }
  }, []);

  const scheduleLogPersist = useCallback((log: TasbihLogEntity) => {
    pendingLogRef.current = log;
    if (logWriteTimerRef.current === null) {
      logWriteTimerRef.current = window.setTimeout(() => {
        logWriteTimerRef.current = null;
        if (pendingLogRef.current) {
          const toSave = pendingLogRef.current;
          pendingLogRef.current = null;
          void hidayaDb.upsertLog(toSave);
        }
      }, 140);
    }
  }, []);

  const updatePreferences = useCallback(
    (patch: Partial<AppPreferences>) => {
      const next: AppPreferences = {
        ...prefsRef.current,
        ...patch,
        updatedAt: Date.now(),
      };
      persistPreferences(next);
    },
    [persistPreferences]
  );

  const updateQuietHours = useCallback(
    (patch: Partial<QuietHoursConfig>) => {
      const current = prefsRef.current;
      const next: AppPreferences = {
        ...current,
        quietHours: {
          ...current.quietHours,
          ...patch,
        },
        updatedAt: Date.now(),
      };
      persistPreferences(next);
    },
    [persistPreferences]
  );

  const updatePrayerSettings = useCallback(
    (patch: Partial<PrayerSettingsConfig>) => {
      const current = prefsRef.current;
      const base = current.prayerSettings ?? DEFAULT_PREFERENCES.prayerSettings!;
      const nextSettings: PrayerSettingsConfig = {
        ...base,
        ...patch,
        perPrayerEnabled: {
          ...base.perPrayerEnabled,
          ...(patch.perPrayerEnabled ?? {}),
        },
      };
      persistPreferences({
        ...current,
        prayerSettings: nextSettings,
        updatedAt: Date.now(),
      });
    },
    [persistPreferences]
  );

  const syncPrayerTimesNow = useCallback(
    async (overridePatch?: Partial<PrayerSettingsConfig>): Promise<boolean> => {
      const current = prefsRef.current;
      const base = current.prayerSettings ?? DEFAULT_PREFERENCES.prayerSettings!;
      const ps: PrayerSettingsConfig = {
        ...base,
        ...(overridePatch ?? {}),
        perPrayerEnabled: {
          ...base.perPrayerEnabled,
          ...(overridePatch?.perPrayerEnabled ?? {}),
        },
      };
      const city = getCityById(ps.cityId);
      const now = new Date();
      const dateKey = formatLocalDateKey(now);
      const lat = typeof ps.customLat === 'number' ? ps.customLat : city.lat;
      const lng = typeof ps.customLng === 'number' ? ps.customLng : city.lng;
      const expectedKey = buildPrayerCacheKey(dateKey, lat, lng, city.method, ps.asrHanafi);

      // Immediately surface any valid local cache before hitting network
      const cached = loadCachedOnlineTimings(expectedKey);
      if (cached) {
        setOnlinePrayerCache(cached);
      }

      setPrayerSyncStatus('syncing');
      const fetched = await fetchOnlinePrayerTimes({
        city,
        date: now,
        asrHanafi: ps.asrHanafi,
        latOverride: ps.customLat,
        lngOverride: ps.customLng,
        locationLabelOverride: ps.customLocationLabel,
      });

      if (fetched) {
        setOnlinePrayerCache(fetched);
        setPrayerSyncStatus('synced');
        updatePrayerSettings({
          ...(overridePatch ?? {}),
          sourceMode: 'online',
          lastSyncedAt: fetched.fetchedAt,
        });
        showToast(`تم تحديث مواقيت الصلاة أونلاين (${fetched.locationLabelAr}).`, 'success');
        return true;
      }

      setPrayerSyncStatus('offline_fallback');
      if (cached) {
        showToast('لا يوجد اتصال — تم استخدام آخر مواقيت محفوظة.', 'warning');
      } else {
        showToast('لا يوجد اتصال — تم التحويل للحساب الفلكي أوفلاين.', 'warning');
      }
      return false;
    },
    [updatePrayerSettings, showToast]
  );

  // Auto-sync daily online timings when user selects Online mode
  const activePrayerSourceMode = preferences.prayerSettings?.sourceMode ?? 'offline';
  const activePrayerCityId = preferences.prayerSettings?.cityId ?? 'riyadh';
  const activePrayerHanafi = preferences.prayerSettings?.asrHanafi ?? false;
  const activePrayerCustomLat = preferences.prayerSettings?.customLat ?? null;
  const activePrayerCustomLng = preferences.prayerSettings?.customLng ?? null;

  useEffect(() => {
    if (!isReady) return;
    if (activePrayerSourceMode !== 'online') {
      setPrayerSyncStatus('idle');
      return;
    }
    const city = getCityById(activePrayerCityId);
    const now = new Date();
    const dateKey = formatLocalDateKey(now);
    const lat = typeof activePrayerCustomLat === 'number' ? activePrayerCustomLat : city.lat;
    const lng = typeof activePrayerCustomLng === 'number' ? activePrayerCustomLng : city.lng;
    const expectedKey = buildPrayerCacheKey(dateKey, lat, lng, city.method, activePrayerHanafi);
    const cached = loadCachedOnlineTimings(expectedKey);
    if (cached) {
      setOnlinePrayerCache(cached);
      setPrayerSyncStatus('synced');
      return;
    }
    void syncPrayerTimesNow();
  }, [
    isReady,
    activePrayerSourceMode,
    activePrayerCityId,
    activePrayerHanafi,
    activePrayerCustomLat,
    activePrayerCustomLng,
    syncPrayerTimesNow,
  ]);

  const updateSalawatSchedule = useCallback(
    (patch: Partial<SalawatScheduleConfig>) => {
      const current = prefsRef.current;
      const nextSchedule: SalawatScheduleConfig = {
        ...current.salawatSchedule,
        ...patch,
      };
      const next: AppPreferences = {
        ...current,
        salawatSchedule: nextSchedule,
        salawatReminderEnabled: nextSchedule.enabled,
        salawatIntervalMinutes: nextSchedule.intervalMinutes,
        updatedAt: Date.now(),
      };
      persistPreferences(next);
    },
    [persistPreferences]
  );

  const setDisplayMode = useCallback(
    (mode: CounterDisplayMode) => updatePreferences({ counterDisplayMode: mode }),
    [updatePreferences]
  );

  const setBeadMaterial = useCallback(
    (material: BeadMaterial) => updatePreferences({ beadMaterial: material }),
    [updatePreferences]
  );

  const setThemeMode = useCallback(
    (mode: AppThemeMode) => updatePreferences({ themeMode: mode }),
    [updatePreferences]
  );

  const toggleTheme = useCallback(() => {
    const next =
      prefsRef.current.themeMode === 'dark_emerald' ? 'ivory_light' : 'dark_emerald';
    updatePreferences({ themeMode: next });
  }, [updatePreferences]);

  const activeDhikr = useMemo(() => {
    return (
      athkar.find((item) => item.id === preferences.activeDhikrId) ??
      athkar[0] ??
      DEFAULT_ATHKAR_SEED[0]
    );
  }, [athkar, preferences.activeDhikrId]);

  const incrementCounter = useCallback(
    (mechanical = false) => {
      const prefs = prefsRef.current;
      const currentDhikr =
        athkarRef.current.find((a) => a.id === prefs.activeDhikrId) ??
        athkarRef.current[0] ??
        DEFAULT_ATHKAR_SEED[0];

      const nextSessionCount = prefs.sessionCount + 1;
      const target = Math.max(1, currentDhikr.targetCount);
      const completedCycle = nextSessionCount % target === 0;

      const dateKey = formatLocalDateKey();
      const logId = `${currentDhikr.id}_${dateKey}`;
      const existing = logsRef.current.find((l) => l.id === logId);
      const updatedLog: TasbihLogEntity = {
        id: logId,
        dhikrId: currentDhikr.id,
        dateKey,
        count: (existing?.count ?? 0) + 1,
        completedCycles: (existing?.completedCycles ?? 0) + (completedCycle ? 1 : 0),
        updatedAt: Date.now(),
      };

      setLogs((prev) => {
        const idx = prev.findIndex((l) => l.id === logId);
        if (idx >= 0) {
          return prev.map((l, i) => (i === idx ? updatedLog : l));
        }
        return [...prev, updatedLog];
      });
      scheduleLogPersist(updatedLog);

      persistPreferences({
        ...prefs,
        activeDhikrId: currentDhikr.id,
        sessionCount: nextSessionCount,
        updatedAt: Date.now(),
      });

      if (completedCycle) {
        setCycleJustCompleted(Date.now());
        if (prefs.hapticEnabled) triggerHaptic('cycle', prefs.hapticStrength);
        if (prefs.soundEnabled) playCycleCompleteChime();

        // Auto-advance inside Morning/Evening wird when enabled
        const shouldAutoAdvance =
          prefs.autoAdvanceWird &&
          (currentDhikr.category === 'morning' || currentDhikr.category === 'evening');

        if (shouldAutoAdvance) {
          const sameCat = athkarRef.current
            .filter((a) => a.category === currentDhikr.category)
            .sort((a, b) => a.sortOrder - b.sortOrder);
          const idx = sameCat.findIndex((a) => a.id === currentDhikr.id);
          if (idx >= 0 && idx + 1 < sameCat.length) {
            const nextDhikrItem = sameCat[idx + 1];
            persistPreferences({
              ...prefs,
              activeDhikrId: nextDhikrItem.id,
              sessionCount: 0,
              updatedAt: Date.now(),
            });
            showToast(`أحسنت! تم الانتقال تلقائياً إلى الذكر التالي في الورد`, 'success');
          } else {
            showToast(`تقبل الله! اكتمل هذا الذكر (${target})`, 'success');
          }
        } else {
          showToast(`تمت دورة كاملة (${target}) من الذكر`, 'success');
        }
      } else {
        if (prefs.hapticEnabled) triggerHaptic('tap', prefs.hapticStrength);
        if (prefs.soundEnabled) {
          playTapClickSound(mechanical || prefs.counterDisplayMode === 'mechanical');
        }
      }
    },
    [persistPreferences, scheduleLogPersist, showToast]
  );

  const decrementCounter = useCallback(() => {
    const prefs = prefsRef.current;
    if (prefs.sessionCount <= 0) return;

    const currentDhikr =
      athkarRef.current.find((a) => a.id === prefs.activeDhikrId) ??
      athkarRef.current[0] ??
      DEFAULT_ATHKAR_SEED[0];

    const target = Math.max(1, currentDhikr.targetCount);
    const wasCycleComplete = prefs.sessionCount % target === 0;
    const nextSessionCount = prefs.sessionCount - 1;

    const dateKey = formatLocalDateKey();
    const logId = `${currentDhikr.id}_${dateKey}`;
    const existing = logsRef.current.find((l) => l.id === logId);
    if (existing && existing.count > 0) {
      const updatedLog: TasbihLogEntity = {
        ...existing,
        count: Math.max(0, existing.count - 1),
        completedCycles: Math.max(0, existing.completedCycles - (wasCycleComplete ? 1 : 0)),
        updatedAt: Date.now(),
      };
      setLogs((prev) => prev.map((l) => (l.id === logId ? updatedLog : l)));
      scheduleLogPersist(updatedLog);
    }

    persistPreferences({
      ...prefs,
      sessionCount: nextSessionCount,
      updatedAt: Date.now(),
    });
    if (prefs.hapticEnabled) triggerHaptic('tap', prefs.hapticStrength);
  }, [persistPreferences, scheduleLogPersist]);

  const resetCurrentCounter = useCallback(() => {
    updatePreferences({ sessionCount: 0 });
    showToast('تم تصفير الجلسة الحالية مع حفظ السجل الإحصائي.', 'info');
  }, [updatePreferences, showToast]);

  const selectDhikr = useCallback(
    (dhikrId: string, navigateToCounter = false) => {
      updatePreferences({ activeDhikrId: dhikrId, sessionCount: 0 });
      if (navigateToCounter) {
        setActiveRoute('counter');
      }
    },
    [updatePreferences]
  );

  const nextDhikr = useCallback(() => {
    const list = athkarRef.current;
    if (list.length === 0) return;
    const currentIdx = list.findIndex((a) => a.id === prefsRef.current.activeDhikrId);
    const nextItem = list[(currentIdx + 1) % list.length];
    updatePreferences({ activeDhikrId: nextItem.id, sessionCount: 0 });
  }, [updatePreferences]);

  const updateActiveTarget = useCallback((targetCount: number) => {
    const clamped = Math.max(1, Math.min(10000, Math.round(targetCount)));
    const activeId = prefsRef.current.activeDhikrId;
    setAthkar((prev) =>
      prev.map((item) => {
        if (item.id !== activeId) return item;
        const updated = { ...item, targetCount: clamped };
        void hidayaDb.upsertDhikr(updated);
        return updated;
      })
    );
  }, []);

  const stopDhikrAudio = useCallback(() => {
    stopActiveAudio();
    setIsPlayingAudio(false);
  }, []);

  const playSalawatAudioNow = useCallback(() => {
    const sched = prefsRef.current.salawatSchedule;
    playSalawatWithFallback(
      {
        customDataUrl: sched?.customAudioDataUrl,
        bundledUrl: SALAWAT_AUDIO_URL,
        fallbackText: 'صَلِّ عَلَى مُحَمَّدٍ',
      },
      {
        onStart: () => setIsPlayingAudio(true),
        onEnd: () => setIsPlayingAudio(false),
        onError: () => setIsPlayingAudio(false),
      }
    );
  }, []);

  const dismissSalawatPrompt = useCallback(() => {
    setSalawatPromptOpen(false);
  }, []);

  const acknowledgeSalawat = useCallback(() => {
    const dateKey = formatLocalDateKey();
    const dhikrId = 'dhikr-salawat';
    const logId = `${dhikrId}_${dateKey}`;
    const existing = logsRef.current.find((l) => l.id === logId);
    const updatedLog: TasbihLogEntity = {
      id: logId,
      dhikrId,
      dateKey,
      count: (existing?.count ?? 0) + 1,
      completedCycles: existing?.completedCycles ?? 0,
      updatedAt: Date.now(),
    };
    setLogs((prev) => {
      const idx = prev.findIndex((l) => l.id === logId);
      if (idx >= 0) return prev.map((l, i) => (i === idx ? updatedLog : l));
      return [...prev, updatedLog];
    });
    void hidayaDb.upsertLog(updatedLog);
    setSalawatPromptOpen(false);
    showToast('تقبل الله صلاتك على النبي ﷺ (+1)', 'success');
  }, [showToast]);

  const snoozeSalawat15m = useCallback(() => {
    setSalawatPromptOpen(false);
    if (snoozeTimerRef.current) window.clearTimeout(snoozeTimerRef.current);
    snoozeTimerRef.current = window.setTimeout(() => {
      const now = new Date();
      const hhmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
      if (!isTimeInQuietHours(hhmm, prefsRef.current.quietHours)) {
        setSalawatPromptOpen(true);
        if (prefsRef.current.soundEnabled) playSalawatAudioNow();
        sendSystemNotification(
          'تذكير الصلاة على النبي ﷺ',
          'اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ',
          'hidaya-salawat'
        );
      }
    }, 15 * 60 * 1000);
    showToast('تم تأجيل تذكير الصلاة على النبي ﷺ لمدة 15 دقيقة.', 'info');
  }, [playSalawatAudioNow, showToast]);

  const playDhikrAudio = useCallback(
    (dhikr?: DhikrEntity) => {
      if (isPlayingAudio) {
        stopDhikrAudio();
        return;
      }
      const target =
        dhikr ??
        athkarRef.current.find((a) => a.id === prefsRef.current.activeDhikrId) ??
        athkarRef.current[0];
      if (!target) return;

      if (target.audioUrl) {
        playAudioClip(target.audioUrl, {
          onStart: () => setIsPlayingAudio(true),
          onEnd: () => setIsPlayingAudio(false),
          onError: () => {
            speakArabicText(target.text, {
              onStart: () => setIsPlayingAudio(true),
              onEnd: () => setIsPlayingAudio(false),
              onError: () => {
                setIsPlayingAudio(false);
                showToast('القراءة الصوتية غير مدعومة في هذا المتصفح.', 'warning');
              },
            });
          },
        });
        return;
      }

      speakArabicText(target.text, {
        onStart: () => setIsPlayingAudio(true),
        onEnd: () => setIsPlayingAudio(false),
        onError: () => {
          setIsPlayingAudio(false);
          showToast('القراءة الصوتية غير مدعومة في هذا المتصفح.', 'warning');
        },
      });
    },
    [isPlayingAudio, stopDhikrAudio, showToast]
  );

  // Athkar CRUD
  const toggleFavorite = useCallback((id: string) => {
    setAthkar((prev) =>
      prev.map((item) => {
        if (item.id !== id) return item;
        const updated = { ...item, isFavorite: !item.isFavorite };
        void hidayaDb.upsertDhikr(updated);
        return updated;
      })
    );
  }, []);

  const addCustomDhikr = useCallback(
    (draft: DhikrDraft): { ok: boolean; error?: string } => {
      const text = draft.text.trim();
      const target = Math.round(Number(draft.targetCount));
      if (!text) return { ok: false, error: 'يرجى إدخال نص الذكر.' };
      if (!Number.isFinite(target) || target < 1 || target > 10000) {
        return { ok: false, error: 'يجب أن يكون عدد التكرار بين 1 و 10000.' };
      }

      const maxOrder = athkarRef.current.reduce((m, a) => Math.max(m, a.sortOrder), 0);
      const item: DhikrEntity = {
        id: makeId('custom'),
        text,
        virtue: draft.virtue?.trim() || undefined,
        source: draft.source?.trim() || 'ذكر مخصص',
        grade: draft.grade?.trim() || undefined,
        category: draft.category,
        targetCount: target,
        isFavorite: true,
        isCustom: true,
        sortOrder: maxOrder + 1,
        createdAt: Date.now(),
      };

      setAthkar((prev) => [...prev, item]);
      void hidayaDb.upsertDhikr(item);
      showToast('تمت إضافة الذكر المخصص.', 'success');
      return { ok: true };
    },
    [showToast]
  );

  const updateCustomDhikr = useCallback(
    (id: string, draft: DhikrDraft): { ok: boolean; error?: string } => {
      const text = draft.text.trim();
      const target = Math.round(Number(draft.targetCount));
      if (!text) return { ok: false, error: 'يرجى إدخال نص الذكر.' };
      if (!Number.isFinite(target) || target < 1 || target > 10000) {
        return { ok: false, error: 'يجب أن يكون عدد التكرار بين 1 و 10000.' };
      }

      setAthkar((prev) =>
        prev.map((item) => {
          if (item.id !== id) return item;
          const updated: DhikrEntity = {
            ...item,
            text,
            virtue: draft.virtue?.trim() || undefined,
            source: draft.source?.trim() || 'ذكر مخصص',
            grade: draft.grade?.trim() || undefined,
            category: draft.category,
            targetCount: target,
          };
          void hidayaDb.upsertDhikr(updated);
          return updated;
        })
      );
      showToast('تم تحديث الذكر.', 'success');
      return { ok: true };
    },
    [showToast]
  );

  const deleteCustomDhikr = useCallback(
    (id: string) => {
      setAthkar((prev) => {
        const next = prev.filter((item) => item.id !== id);
        if (prefsRef.current.activeDhikrId === id && next.length > 0) {
          persistPreferences({
            ...prefsRef.current,
            activeDhikrId: next[0].id,
            sessionCount: 0,
            updatedAt: Date.now(),
          });
        }
        return next;
      });
      void hidayaDb.deleteDhikr(id);
      showToast('تم حذف الذكر المخصص.', 'info');
    },
    [persistPreferences, showToast]
  );

  // Reminders CRUD
  const addReminder = useCallback(
    (draft: ReminderDraft): { ok: boolean; error?: string } => {
      const title = draft.title.trim();
      if (!title) return { ok: false, error: 'يرجى إدخال عنوان التذكير.' };
      if (!/^([01]\d|2[0-3]):([0-5]\d)$/.test(draft.timeHHMM)) {
        return { ok: false, error: 'صيغة الوقت غير صحيحة.' };
      }
      if (draft.daysOfWeek.length === 0) {
        return { ok: false, error: 'اختر يوماً واحداً على الأقل للتكرار.' };
      }

      const item: ReminderEntity = {
        id: makeId('rem'),
        title,
        spokenText: draft.spokenText.trim() || title,
        timeHHMM: draft.timeHHMM,
        daysOfWeek: Array.from(new Set(draft.daysOfWeek)).sort(),
        enabled: draft.enabled,
        alertMode: draft.alertMode,
        createdAt: Date.now(),
      };
      setReminders((prev) => [...prev, item]);
      void hidayaDb.upsertReminder(item);
      showToast('تم حفظ التذكير الجديد.', 'success');
      return { ok: true };
    },
    [showToast]
  );

  const updateReminder = useCallback((id: string, patch: Partial<ReminderEntity>) => {
    setReminders((prev) =>
      prev.map((item) => {
        if (item.id !== id) return item;
        const updated = { ...item, ...patch };
        void hidayaDb.upsertReminder(updated);
        return updated;
      })
    );
  }, []);

  const toggleReminder = useCallback((id: string) => {
    setReminders((prev) =>
      prev.map((item) => {
        if (item.id !== id) return item;
        const updated = { ...item, enabled: !item.enabled };
        void hidayaDb.upsertReminder(updated);
        return updated;
      })
    );
  }, []);

  const deleteReminder = useCallback(
    (id: string) => {
      setReminders((prev) => prev.filter((item) => item.id !== id));
      void hidayaDb.deleteReminder(id);
      showToast('تم حذف التذكير.', 'info');
    },
    [showToast]
  );

  // Backup Schema v2
  const exportBackupJson = useCallback(() => {
    const payload = buildBackupPayloadV2(
      athkarRef.current,
      logsRef.current,
      remindersRef.current,
      prefsRef.current
    );
    const json = JSON.stringify(payload, null, 2);
    const blob = new Blob([json], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `hidaya-backup-v2-${formatLocalDateKey()}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    showToast('تم تصدير النسخة الاحتياطية (Schema v2).', 'success');
  }, [showToast]);

  const validateBackup = useCallback(
    (rawJson: string): BackupValidationResult => validateAndParseBackup(rawJson),
    []
  );

  const applyBackup = useCallback(
    async (payload: BackupPayloadV2, strategy: 'merge' | 'replace') => {
      if (strategy === 'merge') {
        const merged = mergeBackupData(
          {
            athkar: athkarRef.current,
            logs: logsRef.current,
            reminders: remindersRef.current,
          },
          payload
        );
        setAthkar(merged.athkar);
        setLogs(merged.logs);
        setReminders(merged.reminders);
        await Promise.all([
          hidayaDb.replaceAthkar(merged.athkar),
          hidayaDb.replaceLogs(merged.logs),
          hidayaDb.replaceReminders(merged.reminders),
        ]);
        showToast('تم دمج بيانات النسخة الاحتياطية بنجاح.', 'success');
      } else {
        setAthkar(payload.athkar);
        setLogs(payload.logs);
        setReminders(payload.reminders);
        persistPreferences(payload.preferences);
        await Promise.all([
          hidayaDb.replaceAthkar(payload.athkar),
          hidayaDb.replaceLogs(payload.logs),
          hidayaDb.replaceReminders(payload.reminders),
        ]);
        showToast('تم استبدال البيانات بالنسخة الاحتياطية بنجاح.', 'success');
      }
    },
    [persistPreferences, showToast]
  );

  // In-app reminder scheduler (respecting Quiet Hours)
  useEffect(() => {
    if (!isReady) return;
    const interval = window.setInterval(() => {
      const now = new Date();
      const hh = String(now.getHours()).padStart(2, '0');
      const mm = String(now.getMinutes()).padStart(2, '0');
      const currentHHMM = `${hh}:${mm}`;
      const dayOfWeek = now.getDay();
      const todayKey = formatLocalDateKey(now);

      if (isTimeInQuietHours(currentHHMM, prefsRef.current.quietHours)) {
        return;
      }

      remindersRef.current.forEach((rem) => {
        if (!rem.enabled) return;
        if (rem.timeHHMM !== currentHHMM) return;
        if (!rem.daysOfWeek.includes(dayOfWeek)) return;
        if (rem.lastTriggeredDateKey === todayKey) return;

        const updated: ReminderEntity = { ...rem, lastTriggeredDateKey: todayKey };
        setReminders((prev) => prev.map((r) => (r.id === rem.id ? updated : r)));
        void hidayaDb.upsertReminder(updated);

        previewReminderAlert(rem.alertMode, rem.spokenText, rem.audioUrl);
        showToast(`تذكير: ${rem.title}`, 'info');
        sendSystemNotification(rem.title, rem.spokenText, `hidaya-rem-${rem.id}`);
      });
    }, 25000);
    return () => window.clearInterval(interval);
  }, [isReady, showToast]);

  // Multi-mode Salawat Reminder Scheduler: interval / fixed_times / smart_random
  useEffect(() => {
    const sched = preferences.salawatSchedule;
    if (!isReady || !sched.enabled) return;

    const triggerSalawat = () => {
      const now = new Date();
      const hhmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
      if (isTimeInQuietHours(hhmm, prefsRef.current.quietHours)) return;

      setSalawatPromptOpen(true);
      if (prefsRef.current.soundEnabled) {
        playSalawatAudioNow();
      }
      sendSystemNotification(
        'تذكير الصلاة على النبي ﷺ',
        'اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ',
        'hidaya-salawat'
      );
    };

    if (sched.mode === 'interval') {
      const mins = Math.max(1, sched.intervalMinutes || 15);
      const timer = window.setInterval(triggerSalawat, mins * 60 * 1000);
      return () => window.clearInterval(timer);
    }

    if (sched.mode === 'fixed_times') {
      const timer = window.setInterval(() => {
        const now = new Date();
        const hhmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
        const stamp = `${formatLocalDateKey(now)}_${hhmm}`;
        if (sched.fixedTimes.includes(hhmm) && lastFixedTriggerRef.current !== stamp) {
          lastFixedTriggerRef.current = stamp;
          triggerSalawat();
        }
      }, 20000);
      return () => window.clearInterval(timer);
    }

    // smart_random mode
    let timeoutId: number | null = null;
    const scheduleNext = () => {
      const minM = Math.max(5, sched.randomMinMinutes || 25);
      const maxM = Math.max(minM + 5, sched.randomMaxMinutes || 65);
      const randomMs = (minM + Math.random() * (maxM - minM)) * 60 * 1000;
      timeoutId = window.setTimeout(() => {
        triggerSalawat();
        scheduleNext();
      }, randomMs);
    };
    scheduleNext();
    return () => {
      if (timeoutId) window.clearTimeout(timeoutId);
    };
  }, [
    isReady,
    preferences.salawatSchedule,
    playSalawatAudioNow,
  ]);

  // Exact-time Offline Prayer Reminder Scheduler (Arab & Islamic World Cities)
  useEffect(() => {
    if (!isReady) return;
    const timer = window.setInterval(() => {
      const ps = prefsRef.current.prayerSettings ?? DEFAULT_PREFERENCES.prayerSettings!;
      if (!ps.alertsEnabled) return;

      const now = new Date();
      const city = getCityById(ps.cityId);
      const baseDaily = calculateDailyPrayerTimes(city, now, undefined, ps.asrHanafi);
      const todayKey = formatLocalDateKey(now);
      const lat = typeof ps.customLat === 'number' ? ps.customLat : city.lat;
      const lng = typeof ps.customLng === 'number' ? ps.customLng : city.lng;
      const expectedKey = buildPrayerCacheKey(todayKey, lat, lng, city.method, ps.asrHanafi);
      const cached = ps.sourceMode === 'online' ? loadCachedOnlineTimings(expectedKey) : null;
      const { daily } = applyCachedTimingsToDaily(baseDaily, cached, expectedKey);
      const hhmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;

      const style = prefsRef.current.numeralStyle ?? 'western';
      const preOffset = Math.max(0, Math.round(ps.preAlertMinutes ?? 0));
      const baseMode = ps.prayerAlertMode ?? 'chime';

      for (const prayer of daily.prayers) {
        if (!ps.perPrayerEnabled[prayer.key]) continue;

        // 1) Optional pre-prayer reminder
        if (preOffset > 0) {
          const preTime = computePrePrayerMinute(prayer.minutesSinceMidnight, preOffset);
          if (preTime.hhmm === hhmm) {
            const preStamp = `${todayKey}_${city.id}_${prayer.key}_pre_${preOffset}`;
            if (lastPrePrayerAlertRef.current !== preStamp) {
              lastPrePrayerAlertRef.current = preStamp;
              const silencedByQuiet = shouldSilenceForQuietHours(
                hhmm,
                prefsRef.current.quietHours,
                true
              );
              const preSilent = silencedByQuiet || baseMode === 'silent';
              const preTitle = `اقتربت صلاة ${prayer.labelAr}`;
              const preBody = `باقي ${formatDigits(preOffset, style)} دقيقة على أذان صلاة ${prayer.labelAr} في ${city.nameAr}`;
              if (!preSilent && prefsRef.current.soundEnabled) {
                previewReminderAlert('chime', preBody);
              }
              showToast(preTitle, 'info');
              sendSystemNotification(preTitle, preBody, `hidaya-prayer-pre-${prayer.key}`, preSilent);
            }
          }
        }

        // 2) Exact prayer time alert
        if (prayer.time24 !== hhmm) continue;
        const stamp = `${todayKey}_${city.id}_${prayer.key}`;
        if (lastPrayerAlertRef.current === stamp) continue;
        lastPrayerAlertRef.current = stamp;

        const silencedByQuiet = shouldSilenceForQuietHours(
          hhmm,
          prefsRef.current.quietHours,
          true
        );
        const isSilent = silencedByQuiet || baseMode === 'silent';
        const formattedTime = formatDigits(prayer.time12Ar, style);
        const title = `حان وقت صلاة ${prayer.labelAr}`;
        const body = `حان الآن موعد أذان صلاة ${prayer.labelAr} في ${city.nameAr} (${formattedTime})`;
        if (!isSilent && prefsRef.current.soundEnabled) {
          previewReminderAlert(baseMode, body);
        }
        showToast(title, 'success');
        sendSystemNotification(title, body, `hidaya-prayer-${prayer.key}`, isSilent);
      }
    }, 20000);
    return () => window.clearInterval(timer);
  }, [isReady, showToast]);

  // Weekly Friday Salawat Reminder (triggers once per Friday when enabled)
  useEffect(() => {
    if (!isReady) return;
    const storageKey = 'hidaya_friday_salawat_last_date';
    const checkFriday = () => {
      if ((prefsRef.current.fridaySalawatEnabled ?? true) === false) return;
      const now = new Date();
      if (now.getDay() !== 5) return; // 5 = Friday
      const todayKey = formatLocalDateKey(now);
      try {
        if (window.localStorage.getItem(storageKey) === todayKey) return;
        window.localStorage.setItem(storageKey, todayKey);
      } catch {
        return;
      }
      const title = 'جمعة مباركة';
      const body = 'اللهم صلِّ وسلم على نبينا محمد — لا تنسَ الإكثار من الصلاة على النبي ﷺ اليوم';
      showToast(`${title} — ${body}`, 'success');
      sendSystemNotification(title, body, 'hidaya-friday-salawat', false);
    };
    checkFriday();
    const timer = window.setInterval(checkFriday, 60000);
    return () => window.clearInterval(timer);
  }, [isReady, preferences.fridaySalawatEnabled, showToast]);

  // Hardware Volume Keys simulation (Space / ArrowUp / ArrowDown) on Counter route
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (activeRoute !== 'counter' || settingsOpen) return;
      if (!prefsRef.current.volumeKeysEnabled) return;

      const target = e.target as HTMLElement | null;
      if (
        target &&
        (target.tagName === 'INPUT' ||
          target.tagName === 'TEXTAREA' ||
          target.tagName === 'SELECT' ||
          target.isContentEditable)
      ) {
        return;
      }

      if (e.code === 'ArrowUp' || e.code === 'Space') {
        e.preventDefault();
        incrementCounter();
      } else if (e.code === 'ArrowDown') {
        e.preventDefault();
        decrementCounter();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [activeRoute, settingsOpen, incrementCounter, decrementCounter]);

  const todayKey = formatLocalDateKey();
  const todayActiveCount = useMemo(() => {
    const id = `${activeDhikr.id}_${todayKey}`;
    return logs.find((l) => l.id === id)?.count ?? 0;
  }, [logs, activeDhikr.id, todayKey]);

  const salawatTotalCount = useMemo(
    () => logs.filter((l) => l.dhikrId === 'dhikr-salawat').reduce((sum, l) => sum + l.count, 0),
    [logs]
  );

  const stats = useMemo(
    () => computeStatsSummary(logs, athkar),
    [logs, athkar]
  );

  const morningProgress = useMemo(
    () => computeCategoryWirdProgress(athkar, logs, 'morning', todayKey),
    [athkar, logs, todayKey]
  );

  const eveningProgress = useMemo(
    () => computeCategoryWirdProgress(athkar, logs, 'evening', todayKey),
    [athkar, logs, todayKey]
  );

  const value = useMemo<AppContextValue>(
    () => ({
      isReady,
      activeRoute,
      setActiveRoute,
      settingsOpen,
      setSettingsOpen,
      menuOpen,
      setMenuOpen,
      prayerModalOpen,
      prayerModalTab,
      openPrayerModal,
      closePrayerModal,
      dailyWirdOpen,
      setDailyWirdOpen,
      athkar,
      logs,
      reminders,
      preferences,
      activeDhikr,
      todayActiveCount,
      todayTotalCount: stats.todayCount,
      salawatTotalCount,
      prayerSyncStatus,
      onlinePrayerCache,
      stats,
      morningProgress,
      eveningProgress,
      cycleJustCompleted,
      isPlayingAudio,
      salawatPromptOpen,
      acknowledgeSalawat,
      snoozeSalawat15m,
      dismissSalawatPrompt,
      toast,
      dismissToast,
      showToast,
      incrementCounter,
      decrementCounter,
      resetCurrentCounter,
      selectDhikr,
      nextDhikr,
      updateActiveTarget,
      playDhikrAudio,
      playSalawatAudioNow,
      stopDhikrAudio,
      setDisplayMode,
      setBeadMaterial,
      setThemeMode,
      toggleTheme,
      updatePreferences,
      updateSalawatSchedule,
      updateQuietHours,
      updatePrayerSettings,
      syncPrayerTimesNow,
      toggleFavorite,
      addCustomDhikr,
      updateCustomDhikr,
      deleteCustomDhikr,
      addReminder,
      updateReminder,
      deleteReminder,
      toggleReminder,
      exportBackupJson,
      validateBackup,
      applyBackup,
    }),
    [
      isReady,
      activeRoute,
      settingsOpen,
      menuOpen,
      prayerModalOpen,
      prayerModalTab,
      openPrayerModal,
      closePrayerModal,
      dailyWirdOpen,
      athkar,
      logs,
      reminders,
      preferences,
      activeDhikr,
      todayActiveCount,
      salawatTotalCount,
      prayerSyncStatus,
      onlinePrayerCache,
      stats,
      morningProgress,
      eveningProgress,
      cycleJustCompleted,
      isPlayingAudio,
      salawatPromptOpen,
      acknowledgeSalawat,
      snoozeSalawat15m,
      dismissSalawatPrompt,
      toast,
      dismissToast,
      showToast,
      incrementCounter,
      decrementCounter,
      resetCurrentCounter,
      selectDhikr,
      nextDhikr,
      updateActiveTarget,
      playDhikrAudio,
      playSalawatAudioNow,
      stopDhikrAudio,
      setDisplayMode,
      setBeadMaterial,
      setThemeMode,
      toggleTheme,
      updatePreferences,
      updateSalawatSchedule,
      updateQuietHours,
      updatePrayerSettings,
      syncPrayerTimesNow,
      toggleFavorite,
      addCustomDhikr,
      updateCustomDhikr,
      deleteCustomDhikr,
      addReminder,
      updateReminder,
      deleteReminder,
      toggleReminder,
      exportBackupJson,
      validateBackup,
      applyBackup,
    ]
  );

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
};

export function useApp(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used inside AppProvider');
  return ctx;
}
