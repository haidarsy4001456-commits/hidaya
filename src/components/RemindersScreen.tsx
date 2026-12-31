import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Bell,
  Clock,
  Moon,
  Plus,
  Trash2,
  Volume2,
  X,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import type { ReminderAlertMode, ReminderEntity } from '../types/hidaya';
import { useApp } from '../context/AppContext';
import {
  computePrePrayerMinute,
  formatLocalDateKey,
  isQuietHoursActiveNow,
  isTimeInQuietHours,
  previewReminderAlert,
} from '../services/soundAndTts';
import { formatDigits } from '../services/numerals';
import { ALERT_MODE_LABELS, DAYS_OF_WEEK_AR } from '../services/statsEngine';
import { getCityById } from '../data/islamicCities';
import { calculateDailyPrayerTimes, type PrayerKey } from '../services/prayerEngine';
import {
  applyCachedTimingsToDaily,
  buildPrayerCacheKey,
  loadCachedOnlineTimings,
} from '../services/onlinePrayerSync';
import { DEFAULT_PREFERENCES } from '../data/seedAthkar';

const ALERT_MODES: ReminderAlertMode[] = ['tts', 'chime', 'silent'];
const PRE_ALERT_OPTIONS = [0, 5, 10, 15, 20, 30];
const QUIET_PRESETS = [
  { start: '23:00', end: '05:00', label: '23:00 – 05:00' },
  { start: '22:00', end: '06:00', label: '22:00 – 06:00' },
  { start: '00:00', end: '07:00', label: '00:00 – 07:00' },
];

const ATHKAR_PRESETS: Array<{
  title: string;
  spokenText: string;
  timeHHMM: string;
  alertMode: ReminderAlertMode;
}> = [
  {
    title: 'أذكار الصباح',
    spokenText: 'حان وقت أذكار الصباح، أصبحنا وأصبح الملك لله.',
    timeHHMM: '05:30',
    alertMode: 'tts',
  },
  {
    title: 'أذكار المساء',
    spokenText: 'حان وقت أذكار المساء، أمسينا وأمسى الملك لله.',
    timeHHMM: '16:30',
    alertMode: 'tts',
  },
  {
    title: 'أذكار النوم',
    spokenText: 'باسمك اللهم أموت وأحيا.',
    timeHHMM: '22:30',
    alertMode: 'chime',
  },
  {
    title: 'أذكار الاستيقاظ',
    spokenText: 'الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور.',
    timeHHMM: '06:00',
    alertMode: 'chime',
  },
];

export const RemindersScreen: React.FC = () => {
  const {
    reminders,
    preferences,
    updateSalawatSchedule,
    updateQuietHours,
    updatePrayerSettings,
    playSalawatAudioNow,
    addReminder,
    updateReminder,
    toggleReminder,
    deleteReminder,
    showToast,
  } = useApp();

  const [editorOpen, setEditorOpen] = useState(false);
  const [editing, setEditing] = useState<ReminderEntity | null>(null);
  const [newFixedTime, setNewFixedTime] = useState('08:30');
  const audioInputRef = React.useRef<HTMLInputElement | null>(null);

  const [title, setTitle] = useState('');
  const [spokenText, setSpokenText] = useState('');
  const [timeHHMM, setTimeHHMM] = useState('07:00');
  const [daysOfWeek, setDaysOfWeek] = useState<number[]>([0, 1, 2, 3, 4, 5, 6]);
  const [alertMode, setAlertMode] = useState<ReminderAlertMode>('tts');
  const [formError, setFormError] = useState('');

  const [notifPerm, setNotifPerm] = useState<string>(() =>
    typeof Notification !== 'undefined' ? Notification.permission : 'unsupported'
  );

  const { quietHours, salawatSchedule } = preferences;
  const prayerSettings = preferences.prayerSettings ?? DEFAULT_PREFERENCES.prayerSettings!;
  const numeralStyle = preferences.numeralStyle ?? 'western';
  const allowPrayersDuringQuiet = quietHours.allowPrayersDuringQuietHours ?? true;
  const preAlertMinutes = prayerSettings.preAlertMinutes ?? 0;
  const prayerAlertMode: ReminderAlertMode = prayerSettings.prayerAlertMode ?? 'chime';

  const quietActiveNow = isQuietHoursActiveNow(quietHours);

  const city = useMemo(() => {
    const base = getCityById(prayerSettings.cityId);
    if (
      typeof prayerSettings.customLat === 'number' &&
      typeof prayerSettings.customLng === 'number'
    ) {
      return {
        ...base,
        lat: prayerSettings.customLat,
        lng: prayerSettings.customLng,
        nameAr: prayerSettings.customLocationLabel?.trim() || base.nameAr,
      };
    }
    return base;
  }, [
    prayerSettings.cityId,
    prayerSettings.customLat,
    prayerSettings.customLng,
    prayerSettings.customLocationLabel,
  ]);

  const dailyPrayers = useMemo(() => {
    const now = new Date();
    const baseDaily = calculateDailyPrayerTimes(city, now, undefined, prayerSettings.asrHanafi);
    const todayKey = formatLocalDateKey(now);
    const expectedKey = buildPrayerCacheKey(
      todayKey,
      city.lat,
      city.lng,
      city.method,
      prayerSettings.asrHanafi
    );
    const cached =
      prayerSettings.sourceMode === 'online' ? loadCachedOnlineTimings(expectedKey) : null;
    return applyCachedTimingsToDaily(baseDaily, cached, expectedKey).daily;
  }, [city, prayerSettings.asrHanafi, prayerSettings.sourceMode]);

  const requestNotificationPermission = async () => {
    if (typeof Notification === 'undefined') {
      showToast('المتصفح الحالي لا يدعم إشعارات سطح المكتب.', 'warning');
      return;
    }
    try {
      const res = await Notification.requestPermission();
      setNotifPerm(res);
      showToast(
        res === 'granted'
          ? 'تم تفعيل إشعارات المتصفح للتذكيرات.'
          : 'لم تُمنح صلاحية الإشعارات؛ ستعمل التنبيهات داخل التطبيق.',
        res === 'granted' ? 'success' : 'info'
      );
    } catch {
      showToast('تعذر طلب صلاحية الإشعارات.', 'warning');
    }
  };

  const openCreate = (preset?: (typeof ATHKAR_PRESETS)[number]) => {
    setEditing(null);
    setTitle(preset?.title ?? '');
    setSpokenText(preset?.spokenText ?? '');
    setTimeHHMM(preset?.timeHHMM ?? '07:00');
    setDaysOfWeek([0, 1, 2, 3, 4, 5, 6]);
    setAlertMode(preset?.alertMode ?? 'tts');
    setFormError('');
    setEditorOpen(true);
  };

  const openEdit = (rem: ReminderEntity) => {
    setEditing(rem);
    setTitle(rem.title);
    setSpokenText(rem.spokenText);
    setTimeHHMM(rem.timeHHMM);
    setDaysOfWeek(rem.daysOfWeek);
    setAlertMode(rem.alertMode);
    setFormError('');
    setEditorOpen(true);
  };

  const toggleDay = (d: number) => {
    setDaysOfWeek((prev) =>
      prev.includes(d) ? prev.filter((x) => x !== d) : [...prev, d].sort()
    );
  };

  const handleTogglePerPrayer = (key: PrayerKey) => {
    updatePrayerSettings({
      perPrayerEnabled: {
        ...prayerSettings.perPrayerEnabled,
        [key]: !prayerSettings.perPrayerEnabled[key],
      },
    });
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (editing) {
      if (!title.trim()) {
        setFormError('يرجى إدخال عنوان التذكير.');
        return;
      }
      if (daysOfWeek.length === 0) {
        setFormError('اختر يوماً واحداً على الأقل.');
        return;
      }
      updateReminder(editing.id, {
        title: title.trim(),
        spokenText: spokenText.trim() || title.trim(),
        timeHHMM,
        daysOfWeek,
        alertMode,
      });
      showToast('تم تحديث التذكير.', 'success');
      setEditorOpen(false);
    } else {
      const res = addReminder({
        title,
        spokenText,
        timeHHMM,
        daysOfWeek,
        enabled: true,
        alertMode,
      });
      if (!res.ok) {
        setFormError(res.error ?? 'تحقق من البيانات.');
        return;
      }
      setEditorOpen(false);
    }
  };

  const handleImportAudio = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 2 * 1024 * 1024) {
      showToast('الحد الأقصى لحجم الملف الصوتي المحلي هو 2 ميجابايت.', 'warning');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = typeof reader.result === 'string' ? reader.result : '';
      if (dataUrl.startsWith('data:audio/')) {
        updateSalawatSchedule({
          customAudioName: file.name,
          customAudioDataUrl: dataUrl,
        });
        showToast(`تم استيراد الصوت المحلي: ${file.name}`, 'success');
      } else {
        showToast('يرجى اختيار ملف بصيغة mp3 أو m4a صالحة.', 'warning');
      }
    };
    reader.readAsDataURL(file);
    if (audioInputRef.current) audioInputRef.current.value = '';
  };

  const addFixedTime = () => {
    if (!/^([01]\d|2[0-3]):([0-5]\d)$/.test(newFixedTime)) return;
    const next = Array.from(
      new Set([...preferences.salawatSchedule.fixedTimes, newFixedTime])
    ).sort();
    updateSalawatSchedule({ fixedTimes: next });
  };

  const removeFixedTime = (t: string) => {
    updateSalawatSchedule({
      fixedTimes: preferences.salawatSchedule.fixedTimes.filter((x) => x !== t),
    });
  };

  const sendTestNotification = () => {
    const opts: NotificationOptions = {
      body: 'تنبيهات مواقيت الصلاة والأذكار وأوقات السكينة تعمل بنجاح.',
      icon: '/pwa-192x192.png',
      badge: '/pwa-192x192.png',
      dir: 'rtl',
      lang: 'ar',
      tag: 'hidaya-test',
    };
    if (typeof navigator !== 'undefined' && 'serviceWorker' in navigator) {
      navigator.serviceWorker.ready
        .then((reg) => reg.showNotification('إشعار تجريبي — هداية', opts))
        .catch(() => {
          try {
            new Notification('إشعار تجريبي — هداية', opts);
          } catch {
            // ignore
          }
        });
    } else if (typeof Notification !== 'undefined') {
      try {
        new Notification('إشعار تجريبي — هداية', opts);
      } catch {
        // ignore
      }
    }
    showToast('تم إرسال إشعار تجريبي.', 'success');
  };

  const intervalOptions = [
    { mins: 5, label: `${formatDigits(5, numeralStyle)} د` },
    { mins: 15, label: `${formatDigits(15, numeralStyle)} د` },
    { mins: 30, label: `${formatDigits(30, numeralStyle)} د` },
    { mins: 60, label: 'ساعة' },
    { mins: 120, label: 'ساعتين' },
    { mins: 180, label: `${formatDigits(3, numeralStyle)} ساعات` },
    { mins: 240, label: `${formatDigits(4, numeralStyle)} ساعات` },
  ];

  const cardClass =
    'rounded-2xl border border-[#E6DFCE] dark:border-[#DFBE6A]/22 bg-[#FFFFFF] dark:bg-[#122E24] p-4 md:p-5 space-y-4';
  const inputClass =
    'w-full min-h-[42px] rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/22 bg-[#F7F6F0] dark:bg-[#0A1F18] px-3 text-sm text-[#1A2B25] dark:text-[#F5F1E6] focus:outline-none focus:border-[#B5913D] dark:focus:border-[#DFBE6A]';

  return (
    <div className="space-y-4 pb-6">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-3">
        <div>
          <h1 className="text-lg md:text-xl font-bold text-[#1A2B25] dark:text-[#DFBE6A]">
            التنبيهات وأوقات السكينة
          </h1>
          <p className="text-xs md:text-sm text-[#64706A] dark:text-[#9EB5AC] mt-0.5">
            تخصيص تنبيهات مواقيت الصلاة والأذكار وضبط أوقات السكينة
          </p>
        </div>

        <button
          type="button"
          onClick={() => openCreate()}
          className="min-h-[42px] px-4 rounded-xl bg-[#1A2B25] text-[#F5F1E6] dark:bg-[#DFBE6A] dark:text-[#0A1F18] text-sm font-bold flex items-center justify-center gap-2 shrink-0 cursor-pointer hover:opacity-92 transition-opacity"
        >
          <Plus className="w-4 h-4" />
          تذكير جديد
        </button>
      </header>

      {/* 1. Custom Prayer Time Alerts Card */}
      <section className={cardClass}>
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <Bell className="w-5 h-5 text-[#B5913D] dark:text-[#DFBE6A] mt-0.5 shrink-0" />
            <div>
              <h2 className="text-base font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
                تنبيهات مواقيت الصلاة المخصصة
              </h2>
              <p className="text-xs text-[#64706A] dark:text-[#9EB5AC] mt-0.5">
                {city.nameAr} · اختر الصلوات المفعّلة وموعد التنبيه قبل الأذان
              </p>
            </div>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={prayerSettings.alertsEnabled}
            onClick={() => updatePrayerSettings({ alertsEnabled: !prayerSettings.alertsEnabled })}
            className={`w-12 h-7 rounded-full p-0.5 transition-colors shrink-0 flex items-center cursor-pointer ${
              prayerSettings.alertsEnabled
                ? 'bg-[#B5913D] dark:bg-[#DFBE6A]'
                : 'bg-[#D7D2C6] dark:bg-[#1E4436]'
            }`}
          >
            <span
              className={`w-6 h-6 rounded-full bg-white dark:bg-[#0A1F18] transition-transform duration-150 ${
                prayerSettings.alertsEnabled ? '-translate-x-5' : 'translate-x-0'
              }`}
            />
          </button>
        </div>

        <div
          className={`space-y-4 transition-opacity ${
            prayerSettings.alertsEnabled ? 'opacity-100' : 'opacity-50 pointer-events-none'
          }`}
        >
          {/* Per-prayer toggle grid */}
          <div className="grid grid-cols-2 sm:grid-cols-5 gap-2">
            {dailyPrayers.prayers.map((prayer) => {
              const enabled = prayerSettings.perPrayerEnabled[prayer.key];
              const overlapsQuiet =
                quietHours.enabled && isTimeInQuietHours(prayer.time24, quietHours);
              const preInfo =
                preAlertMinutes > 0
                  ? computePrePrayerMinute(prayer.minutesSinceMidnight, preAlertMinutes)
                  : null;
              return (
                <button
                  key={prayer.key}
                  type="button"
                  onClick={() => handleTogglePerPrayer(prayer.key)}
                  className={`rounded-xl border p-2.5 text-center transition-colors cursor-pointer space-y-1 ${
                    enabled
                      ? 'border-[#B5913D] dark:border-[#DFBE6A] bg-[#FBF8F0] dark:bg-[#16382C]'
                      : 'border-[#E6DFCE] dark:border-[#DFBE6A]/15 bg-[#F7F6F0]/60 dark:bg-[#0A1F18]/50 opacity-70'
                  }`}
                >
                  <div className="flex items-center justify-center gap-1">
                    <span className="text-xs font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
                      {prayer.labelAr}
                    </span>
                    {overlapsQuiet && !allowPrayersDuringQuiet && (
                      <Moon className="w-3 h-3 text-[#B5913D] dark:text-[#DFBE6A]" />
                    )}
                  </div>
                  <div
                    dir="ltr"
                    className="text-xs font-mono-tabular font-semibold text-[#B5913D] dark:text-[#DFBE6A]"
                  >
                    {formatDigits(prayer.time24, numeralStyle)}
                  </div>
                  {preInfo && enabled && (
                    <div
                      dir="ltr"
                      className="text-[10px] font-mono-tabular text-[#64706A] dark:text-[#9EB5AC]"
                    >
                      -{formatDigits(preAlertMinutes, numeralStyle)}د ({formatDigits(preInfo.hhmm, numeralStyle)})
                    </div>
                  )}
                </button>
              );
            })}
          </div>

          {/* Pre-prayer offset chips */}
          <div className="space-y-2 pt-3 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/15">
            <div className="flex items-center gap-1.5 text-xs font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
              <Clock className="w-3.5 h-3.5 text-[#B5913D] dark:text-[#DFBE6A]" />
              <span>تنبيه قبل الأذان</span>
            </div>
            <div className="flex flex-wrap gap-1.5">
              {PRE_ALERT_OPTIONS.map((mins) => {
                const active = preAlertMinutes === mins;
                const label =
                  mins === 0 ? 'عند الأذان فقط' : `قبل ${formatDigits(mins, numeralStyle)} د`;
                return (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => updatePrayerSettings({ preAlertMinutes: mins })}
                    className={`min-h-[36px] px-3 rounded-xl border text-xs font-bold transition-colors cursor-pointer ${
                      active
                        ? 'bg-[#1A2B25] text-[#F5F1E6] border-[#1A2B25] dark:bg-[#DFBE6A] dark:text-[#0A1F18] dark:border-[#DFBE6A]'
                        : 'border-[#E6DFCE] dark:border-[#DFBE6A]/22 text-[#64706A] dark:text-[#9EB5AC]'
                    }`}
                  >
                    {label}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Prayer alert mode + test */}
          <div className="flex flex-wrap items-center justify-between gap-2 pt-3 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/15">
            <div className="flex flex-wrap items-center gap-1.5">
              {(['chime', 'tts', 'silent'] as ReminderAlertMode[]).map((m) => {
                const active = prayerAlertMode === m;
                return (
                  <button
                    key={m}
                    type="button"
                    onClick={() => updatePrayerSettings({ prayerAlertMode: m })}
                    className={`min-h-[34px] px-3 rounded-lg border text-xs font-semibold transition-colors cursor-pointer ${
                      active
                        ? 'border-[#B5913D] bg-[#FBF8F0] text-[#1A2B25] dark:border-[#DFBE6A] dark:bg-[#16382C] dark:text-[#DFBE6A]'
                        : 'border-[#E6DFCE] dark:border-[#DFBE6A]/18 text-[#64706A] dark:text-[#9EB5AC]'
                    }`}
                  >
                    {ALERT_MODE_LABELS[m]}
                  </button>
                );
              })}
            </div>
            <button
              type="button"
              onClick={() => {
                previewReminderAlert(
                  prayerAlertMode,
                  `حان الآن موعد أذان صلاة الظهر في ${city.nameAr}`
                );
                showToast(
                  prayerAlertMode === 'silent'
                    ? 'وضع تنبيه الصلاة صامت.'
                    : 'جاري معاينة تنبيه الصلاة...',
                  'info'
                );
              }}
              className="min-h-[36px] px-3.5 rounded-xl border border-[#B5913D]/50 dark:border-[#DFBE6A]/45 text-xs font-bold text-[#1A2B25] dark:text-[#DFBE6A] flex items-center gap-1.5 cursor-pointer"
            >
              <Volume2 className="w-3.5 h-3.5" />
              تجربة تنبيه الصلاة
            </button>
          </div>
        </div>
      </section>

      {/* 2. Quiet Hours / أوقات السكينة Card */}
      <section className={cardClass}>
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <Moon className="w-5 h-5 text-[#B5913D] dark:text-[#DFBE6A] mt-0.5 shrink-0" />
            <div>
              <div className="flex items-center gap-2 flex-wrap">
                <h2 className="text-base font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
                  أوقات السكينة
                </h2>
                <span
                  className={`text-[11px] font-bold px-2 py-0.5 rounded-lg border ${
                    !quietHours.enabled
                      ? 'border-[#E6DFCE] dark:border-[#DFBE6A]/20 text-[#64706A] dark:text-[#9EB5AC]'
                      : quietActiveNow
                      ? 'border-[#B5913D] bg-[#FBF8F0] text-[#9C7934] dark:border-[#DFBE6A] dark:bg-[#2F2614] dark:text-[#DFBE6A]'
                      : 'border-[#34C77B]/40 bg-[#34C77B]/10 text-[#1E7E4D] dark:text-[#34C77B]'
                  }`}
                >
                  {!quietHours.enabled
                    ? 'متوقف'
                    : quietActiveNow
                    ? 'مفعّل الآن'
                    : 'خارج وقت السكينة'}
                </span>
              </div>
              <p className="text-xs text-[#64706A] dark:text-[#9EB5AC] mt-0.5">
                كتم الصوت والقراءة الصوتية تلقائياً أثناء النوم أو الراحة (يدعم الفترات الليلية)
              </p>
            </div>
          </div>

          <button
            type="button"
            role="switch"
            aria-checked={quietHours.enabled}
            onClick={() => updateQuietHours({ enabled: !quietHours.enabled })}
            className={`w-12 h-7 rounded-full p-0.5 transition-colors shrink-0 flex items-center cursor-pointer ${
              quietHours.enabled
                ? 'bg-[#B5913D] dark:bg-[#DFBE6A]'
                : 'bg-[#D7D2C6] dark:bg-[#1E4436]'
            }`}
          >
            <span
              className={`w-6 h-6 rounded-full bg-white dark:bg-[#0A1F18] transition-transform duration-150 ${
                quietHours.enabled ? '-translate-x-5' : 'translate-x-0'
              }`}
            />
          </button>
        </div>

        <div
          className={`space-y-3 pt-3 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/15 transition-opacity ${
            quietHours.enabled ? 'opacity-100' : 'opacity-50 pointer-events-none'
          }`}
        >
          <div className="grid grid-cols-2 gap-3">
            <label className="space-y-1">
              <span className="text-xs text-[#64706A] dark:text-[#9EB5AC]">من الساعة</span>
              <input
                type="time"
                dir="ltr"
                value={quietHours.startHHMM}
                onChange={(e) => updateQuietHours({ startHHMM: e.target.value })}
                className={`${inputClass} font-mono-tabular`}
              />
            </label>
            <label className="space-y-1">
              <span className="text-xs text-[#64706A] dark:text-[#9EB5AC]">إلى الساعة</span>
              <input
                type="time"
                dir="ltr"
                value={quietHours.endHHMM}
                onChange={(e) => updateQuietHours({ endHHMM: e.target.value })}
                className={`${inputClass} font-mono-tabular`}
              />
            </label>
          </div>

          <div className="flex flex-wrap items-center gap-1.5">
            {QUIET_PRESETS.map((preset) => {
              const selected =
                quietHours.startHHMM === preset.start && quietHours.endHHMM === preset.end;
              return (
                <button
                  key={preset.label}
                  type="button"
                  dir="ltr"
                  onClick={() =>
                    updateQuietHours({ startHHMM: preset.start, endHHMM: preset.end })
                  }
                  className={`min-h-[34px] px-3 rounded-lg border text-xs font-mono-tabular font-bold transition-colors cursor-pointer ${
                    selected
                      ? 'bg-[#1A2B25] text-[#F5F1E6] border-[#1A2B25] dark:bg-[#DFBE6A] dark:text-[#0A1F18] dark:border-[#DFBE6A]'
                      : 'border-[#E6DFCE] dark:border-[#DFBE6A]/20 text-[#64706A] dark:text-[#9EB5AC]'
                  }`}
                >
                  {formatDigits(preset.label, numeralStyle)}
                </button>
              );
            })}
          </div>

          <label className="flex items-center justify-between gap-3 rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/18 bg-[#F7F6F0] dark:bg-[#0A1F18] px-3.5 py-2.5 cursor-pointer">
            <div className="space-y-0.5">
              <span className="text-xs font-bold text-[#1A2B25] dark:text-[#F5F1E6] block">
                استثناء مواقيت الصلاة من أوقات السكينة
              </span>
              <span className="text-[11px] text-[#64706A] dark:text-[#9EB5AC] block">
                إبقاء صوت الأذان وتنبيه الفجر مفعّلاً حتى خلال وقت السكينة
              </span>
            </div>
            <input
              type="checkbox"
              checked={allowPrayersDuringQuiet}
              onChange={(e) =>
                updateQuietHours({ allowPrayersDuringQuietHours: e.target.checked })
              }
              className="accent-[#B5913D] dark:accent-[#DFBE6A] w-4 h-4 shrink-0"
            />
          </label>
        </div>

        {/* Browser notification permission & quick test row */}
        <div className="pt-3 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/15 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs text-[#64706A] dark:text-[#9EB5AC]">
          <span>
            {notifPerm === 'granted'
              ? 'الإشعارات الخارجية مفعّلة — يمكنك إرسال إشعار تجريبي للتحقق السريع.'
              : notifPerm === 'unsupported'
              ? 'المتصفح الحالي لا يدعم إشعارات سطح المكتب؛ ستعمل التنبيهات داخل التطبيق.'
              : 'لتلقي إشعارات مواقيت الصلاة والأذكار خارج التطبيق، اسمح بصلاحية الإشعارات.'}
          </span>
          <div className="flex items-center gap-2 shrink-0">
            {notifPerm !== 'granted' && notifPerm !== 'unsupported' && (
              <button
                type="button"
                onClick={() => void requestNotificationPermission()}
                className="min-h-[38px] px-3.5 rounded-xl border border-[#B5913D]/60 dark:border-[#DFBE6A]/45 text-[#1A2B25] dark:text-[#DFBE6A] font-bold flex items-center justify-center gap-1.5 cursor-pointer"
              >
                <Bell className="w-3.5 h-3.5" />
                تفعيل الإشعارات
              </button>
            )}
            {notifPerm === 'granted' && (
              <button
                type="button"
                onClick={sendTestNotification}
                className="min-h-[38px] px-3.5 rounded-xl bg-[#1A2B25] text-[#F5F1E6] dark:bg-[#DFBE6A] dark:text-[#0A1F18] font-bold flex items-center justify-center gap-1.5 cursor-pointer"
              >
                <Bell className="w-3.5 h-3.5" />
                إرسال إشعار تجريبي
              </button>
            )}
          </div>
        </div>
      </section>

      {/* 3. Salawat "كل وقت بوقته" Multi-Mode Scheduler Card */}
      <section className={cardClass}>
        <div className="flex items-start justify-between gap-3">
          <div className="space-y-0.5">
            <h2 className="text-base font-bold text-[#1A2B25] dark:text-[#DFBE6A]">
              الصلاة على النبي ﷺ «كل وقت بوقته»
            </h2>
            <p className="text-xs text-[#64706A] dark:text-[#9EB5AC]">
              يدعم الفواصل الزمنية، المواعيد الثابتة، والنمط العشوائي الذكي مع تراجع تلقائي للصوت.
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={salawatSchedule.enabled}
            onClick={() => {
              const next = !salawatSchedule.enabled;
              updateSalawatSchedule({ enabled: next });
              if (next && notifPerm === 'default') {
                void requestNotificationPermission();
              }
            }}
            className={`w-12 h-7 rounded-full p-0.5 transition-colors shrink-0 flex items-center cursor-pointer ${
              salawatSchedule.enabled
                ? 'bg-[#B5913D] dark:bg-[#DFBE6A]'
                : 'bg-[#D7D2C6] dark:bg-[#1E4436]'
            }`}
          >
            <span
              className={`w-6 h-6 rounded-full bg-white dark:bg-[#0A1F18] transition-transform duration-150 ${
                salawatSchedule.enabled ? '-translate-x-5' : 'translate-x-0'
              }`}
            />
          </button>
        </div>

        <div className="grid grid-cols-3 gap-1.5 rounded-xl bg-[#F7F6F0] dark:bg-[#0A1F18] p-1 border border-[#E6DFCE] dark:border-[#DFBE6A]/18">
          {[
            { id: 'interval' as const, label: 'فواصل زمنية' },
            { id: 'fixed_times' as const, label: 'مواعيد ثابتة' },
            { id: 'smart_random' as const, label: 'عشوائي ذكي' },
          ].map((tab) => {
            const active = salawatSchedule.mode === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => updateSalawatSchedule({ mode: tab.id })}
                className={`min-h-[36px] rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#1A2B25] text-[#F5F1E6] dark:bg-[#DFBE6A] dark:text-[#0A1F18]'
                    : 'text-[#64706A] dark:text-[#9EB5AC]'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>

        {salawatSchedule.mode === 'interval' && (
          <div className="flex items-center gap-1.5 flex-wrap">
            {intervalOptions.map((opt) => {
              const active = salawatSchedule.intervalMinutes === opt.mins;
              return (
                <button
                  key={opt.mins}
                  type="button"
                  onClick={() => updateSalawatSchedule({ intervalMinutes: opt.mins })}
                  className={`min-h-[36px] px-3 rounded-xl border text-xs font-bold transition-colors cursor-pointer ${
                    active
                      ? 'bg-[#1A2B25] text-[#F5F1E6] border-[#1A2B25] dark:bg-[#DFBE6A] dark:text-[#0A1F18] dark:border-[#DFBE6A]'
                      : 'border-[#E6DFCE] dark:border-[#DFBE6A]/22 text-[#64706A] dark:text-[#9EB5AC]'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        )}

        {salawatSchedule.mode === 'fixed_times' && (
          <div className="space-y-2.5">
            <div className="flex items-center gap-2">
              <input
                type="time"
                dir="ltr"
                value={newFixedTime}
                onChange={(e) => setNewFixedTime(e.target.value)}
                className="min-h-[40px] rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/22 bg-[#F7F6F0] dark:bg-[#0A1F18] px-3 text-sm font-mono-tabular"
              />
              <button
                type="button"
                onClick={addFixedTime}
                className="min-h-[40px] px-4 rounded-xl bg-[#1A2B25] text-[#F5F1E6] dark:bg-[#DFBE6A] dark:text-[#0A1F18] text-xs font-bold cursor-pointer"
              >
                + إضافة موعد
              </button>
            </div>
            <div className="flex flex-wrap gap-2">
              {salawatSchedule.fixedTimes.map((t) => (
                <span
                  key={t}
                  dir="ltr"
                  className="inline-flex items-center gap-1.5 px-3 py-1 rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/35 text-xs font-mono-tabular font-bold bg-[#F7F6F0] dark:bg-[#0A1F18]"
                >
                  {formatDigits(t, numeralStyle)}
                  <button
                    type="button"
                    onClick={() => removeFixedTime(t)}
                    aria-label={`حذف ${formatDigits(t, numeralStyle)}`}
                    className="opacity-70 hover:opacity-100 cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </span>
              ))}
            </div>
          </div>
        )}

        {salawatSchedule.mode === 'smart_random' && (
          <div className="grid grid-cols-2 gap-3 text-xs">
            <label className="space-y-1">
              <span className="text-[#64706A] dark:text-[#9EB5AC]">أقل فاصل (دقيقة)</span>
              <input
                type="number"
                dir="ltr"
                min={5}
                max={180}
                value={salawatSchedule.randomMinMinutes}
                onChange={(e) =>
                  updateSalawatSchedule({
                    randomMinMinutes: Math.max(5, Number(e.target.value) || 25),
                  })
                }
                className={`${inputClass} font-mono-tabular`}
              />
            </label>
            <label className="space-y-1">
              <span className="text-[#64706A] dark:text-[#9EB5AC]">أقصى فاصل (دقيقة)</span>
              <input
                type="number"
                dir="ltr"
                min={10}
                max={240}
                value={salawatSchedule.randomMaxMinutes}
                onChange={(e) =>
                  updateSalawatSchedule({
                    randomMaxMinutes: Math.max(10, Number(e.target.value) || 65),
                  })
                }
                className={`${inputClass} font-mono-tabular`}
              />
            </label>
          </div>
        )}

        <div className="pt-3 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/15 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <div className="text-[#64706A] dark:text-[#9EB5AC]">
              مصدر الصوت:{' '}
              <strong className="text-[#1A2B25] dark:text-[#DFBE6A]">
                {salawatSchedule.customAudioName ?? 'salawat_voice.m4a (الافتراضي المرفق)'}
              </strong>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => audioInputRef.current?.click()}
                className="min-h-[34px] px-3 rounded-xl border border-[#B5913D]/50 dark:border-[#DFBE6A]/40 text-[#1A2B25] dark:text-[#DFBE6A] font-bold cursor-pointer"
              >
                استيراد mp3/m4a
              </button>
              {salawatSchedule.customAudioDataUrl && (
                <button
                  type="button"
                  onClick={() =>
                    updateSalawatSchedule({
                      customAudioName: undefined,
                      customAudioDataUrl: undefined,
                    })
                  }
                  className="min-h-[34px] px-2.5 text-[#A33C2C] dark:text-[#F09A8C] font-semibold cursor-pointer"
                >
                  استعادة الافتراضي
                </button>
              )}
              <input
                ref={audioInputRef}
                type="file"
                accept="audio/mpeg,audio/mp4,audio/x-m4a,.mp3,.m4a"
                onChange={handleImportAudio}
                className="hidden"
              />
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <label className="inline-flex items-center gap-2 text-xs text-[#64706A] dark:text-[#9EB5AC] cursor-pointer">
              <input
                type="checkbox"
                checked={salawatSchedule.respectSilentMode}
                onChange={(e) =>
                  updateSalawatSchedule({ respectSilentMode: e.target.checked })
                }
                className="accent-[#B5913D] dark:accent-[#DFBE6A] w-4 h-4"
              />
              احترام وضع الصامت / عدم الإزعاج (DND)
            </label>

            <button
              type="button"
              onClick={playSalawatAudioNow}
              className="gold-listen-btn min-h-[38px] px-4 rounded-xl text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer"
            >
              <Volume2 className="w-4 h-4" />
              تجربة الصوت الآن
            </button>
          </div>
        </div>
      </section>

      {/* 4. Custom Athkar Alerts Section */}
      <section className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <h2 className="text-base font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
            تنبيهات الأذكار المخصصة
          </h2>
          <button
            type="button"
            onClick={() => openCreate()}
            className="text-xs font-bold text-[#B5913D] dark:text-[#DFBE6A] flex items-center gap-1 cursor-pointer"
          >
            <Plus className="w-3.5 h-3.5" />
            إضافة تذكير
          </button>
        </div>

        {/* Quick-add preset chips */}
        <div className="flex flex-wrap gap-1.5">
          {ATHKAR_PRESETS.map((preset) => (
            <button
              key={preset.title}
              type="button"
              onClick={() => openCreate(preset)}
              className="min-h-[32px] px-2.5 rounded-lg border border-[#E6DFCE] dark:border-[#DFBE6A]/22 bg-[#FFFFFF] dark:bg-[#122E24] text-xs text-[#64706A] dark:text-[#9EB5AC] hover:border-[#B5913D] dark:hover:border-[#DFBE6A] cursor-pointer"
            >
              + {preset.title}
            </button>
          ))}
        </div>

        {reminders.length === 0 ? (
          <div className="rounded-2xl border border-[#E6DFCE] dark:border-[#DFBE6A]/22 bg-[#FFFFFF] dark:bg-[#122E24] p-8 text-center">
            <p className="text-base font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
              لا توجد تذكيرات مضافة
            </p>
            <p className="text-sm text-[#64706A] dark:text-[#9EB5AC] mt-1">
              اختر أحد القوالب السريعة أعلاه أو أنشئ تذكيراً مخصصاً.
            </p>
          </div>
        ) : (
          reminders.map((rem) => {
            const overlapsQuiet = isTimeInQuietHours(rem.timeHHMM, quietHours);
            const daysText =
              rem.daysOfWeek.length === 7
                ? 'يومياً'
                : rem.daysOfWeek
                    .map((d) => DAYS_OF_WEEK_AR.find((x) => x.value === d)?.full ?? '')
                    .join('، ');
            return (
              <article
                key={rem.id}
                className="rounded-2xl border border-[#E6DFCE] dark:border-[#DFBE6A]/20 bg-[#FFFFFF] dark:bg-[#122E24] p-4 space-y-3"
              >
                <div className="flex items-start justify-between gap-3">
                  <button
                    type="button"
                    onClick={() => openEdit(rem)}
                    className="text-right flex-1 min-w-0 cursor-pointer"
                  >
                    <div className="flex items-baseline gap-2.5 flex-wrap">
                      <span
                        dir="ltr"
                        className="text-base font-bold font-mono-tabular text-[#B5913D] dark:text-[#DFBE6A]"
                      >
                        {formatDigits(rem.timeHHMM, numeralStyle)}
                      </span>
                      <h3 className="text-sm md:text-base font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
                        {rem.title}
                      </h3>
                    </div>
                    <p className="text-xs text-[#64706A] dark:text-[#9EB5AC] mt-1">
                      {daysText} · {ALERT_MODE_LABELS[rem.alertMode]}
                    </p>
                  </button>

                  <button
                    type="button"
                    role="switch"
                    aria-checked={rem.enabled}
                    onClick={() => toggleReminder(rem.id)}
                    className={`w-12 h-7 rounded-full p-0.5 transition-colors shrink-0 flex items-center cursor-pointer ${
                      rem.enabled
                        ? 'bg-[#B5913D] dark:bg-[#DFBE6A]'
                        : 'bg-[#D7D2C6] dark:bg-[#1E4436]'
                    }`}
                  >
                    <span
                      className={`w-6 h-6 rounded-full bg-white dark:bg-[#0A1F18] transition-transform duration-150 ${
                        rem.enabled ? '-translate-x-5' : 'translate-x-0'
                      }`}
                    />
                  </button>
                </div>

                {rem.spokenText && (
                  <p className="text-xs md:text-sm text-[#4C5C57] dark:text-[#C5D2CC] leading-relaxed">
                    {rem.spokenText}
                  </p>
                )}

                {overlapsQuiet && rem.enabled && (
                  <div className="flex items-center gap-2 text-xs text-[#8A5615] dark:text-[#F0C475] rounded-xl bg-[#FCF5E6] dark:bg-[#2F2614] border border-[#DFBE6A]/35 px-3 py-2">
                    <AlertTriangle className="w-4 h-4 shrink-0" />
                    <span>
                      هذا التوقيت يقع ضمن أوقات السكينة ({formatDigits(quietHours.startHHMM, numeralStyle)} –{' '}
                      {formatDigits(quietHours.endHHMM, numeralStyle)}) وسيُكتم تلقائياً.
                    </span>
                  </div>
                )}

                <div className="pt-2.5 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/14 flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      previewReminderAlert(rem.alertMode, rem.spokenText, rem.audioUrl);
                      showToast(
                        rem.alertMode === 'silent'
                          ? 'وضع التنبيه صامت.'
                          : rem.audioUrl
                          ? 'جاري تشغيل التسجيل الصوتي المرفق...'
                          : 'جاري معاينة صوت التنبيه...',
                        'info'
                      );
                    }}
                    className="min-h-[38px] px-3 rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/22 text-xs font-bold text-[#1A2B25] dark:text-[#DFBE6A] flex items-center gap-1.5 hover:bg-[#F7F6F0] dark:hover:bg-[#16382C] cursor-pointer"
                  >
                    <Volume2 className="w-4 h-4" />
                    تجربة الصوت
                  </button>

                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() => openEdit(rem)}
                      className="min-h-[38px] px-3 rounded-xl text-xs font-semibold text-[#64706A] dark:text-[#9EB5AC] hover:bg-[#F7F6F0] dark:hover:bg-[#16382C] cursor-pointer"
                    >
                      تعديل
                    </button>
                    <button
                      type="button"
                      onClick={() => deleteReminder(rem.id)}
                      aria-label="حذف التذكير"
                      className="min-h-[38px] px-3 rounded-xl flex items-center gap-1 text-xs text-[#A33C2C] dark:text-[#E58A7A] hover:bg-[#FDF1EE] dark:hover:bg-[#3A1E1B] cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                      حذف
                    </button>
                  </div>
                </div>
              </article>
            );
          })
        )}
      </section>

      {/* Add/Edit Modal */}
      <AnimatePresence>
        {editorOpen && (
          <div
            className="fixed inset-0 z-50 flex items-end md:items-center justify-center p-0 md:p-4"
            role="dialog"
            aria-modal="true"
            aria-label={editing ? 'تعديل التذكير' : 'تذكير جديد'}
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setEditorOpen(false)}
              className="absolute inset-0 bg-[#05120E]/65 backdrop-blur-[2px]"
            />
            <motion.form
              onSubmit={handleSave}
              initial={{ y: 36, opacity: 0 }}
              animate={{ y: 0, opacity: 1 }}
              exit={{ y: 24, opacity: 0 }}
              transition={{ duration: 0.18 }}
              className="relative w-full md:max-w-lg rounded-t-3xl md:rounded-2xl border border-[#E6DFCE] dark:border-[#DFBE6A]/28 bg-[#FFFFFF] dark:bg-[#122E24] p-5 space-y-4 max-h-[88vh] overflow-y-auto"
            >
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-bold text-[#1A2B25] dark:text-[#F5F1E6]">
                  {editing ? 'تعديل التذكير' : 'إضافة تذكير جديد'}
                </h2>
                <button
                  type="button"
                  onClick={() => setEditorOpen(false)}
                  aria-label="إغلاق"
                  className="w-10 h-10 rounded-xl flex items-center justify-center hover:bg-[#F7F6F0] dark:hover:bg-[#16382C] cursor-pointer"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>

              <div className="space-y-1.5">
                <label className="text-sm font-semibold">عنوان التذكير *</label>
                <input
                  type="text"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="مثال: أذكار الصباح"
                  className={inputClass}
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label className="text-sm font-semibold">الوقت</label>
                  <input
                    type="time"
                    dir="ltr"
                    value={timeHHMM}
                    onChange={(e) => setTimeHHMM(e.target.value)}
                    className={`${inputClass} font-mono-tabular`}
                  />
                </div>
                <div className="space-y-1.5">
                  <label className="text-sm font-semibold">نوع التنبيه</label>
                  <select
                    value={alertMode}
                    onChange={(e) => setAlertMode(e.target.value as ReminderAlertMode)}
                    className={inputClass}
                  >
                    {ALERT_MODES.map((m) => (
                      <option key={m} value={m}>
                        {ALERT_MODE_LABELS[m]}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="space-y-1.5">
                <label className="text-sm font-semibold">أيام التكرار</label>
                <div className="grid grid-cols-7 gap-1.5">
                  {DAYS_OF_WEEK_AR.map((day) => {
                    const selected = daysOfWeek.includes(day.value);
                    return (
                      <button
                        key={day.value}
                        type="button"
                        onClick={() => toggleDay(day.value)}
                        title={day.full}
                        className={`min-h-[42px] rounded-xl border text-xs font-bold transition-colors cursor-pointer ${
                          selected
                            ? 'bg-[#1A2B25] text-[#F5F1E6] border-[#1A2B25] dark:bg-[#DFBE6A] dark:text-[#0A1F18] dark:border-[#DFBE6A]'
                            : 'border-[#E6DFCE] dark:border-[#DFBE6A]/20 text-[#64706A] dark:text-[#9EB5AC]'
                        }`}
                      >
                        {day.short}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="space-y-1.5">
                <label className="text-sm font-semibold">النص المقروء صوتياً (TTS)</label>
                <textarea
                  rows={2}
                  value={spokenText}
                  onChange={(e) => setSpokenText(e.target.value)}
                  placeholder="النص الذي سيُقرأ بالعربية عند حلول الوقت"
                  className="w-full rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/22 bg-[#F7F6F0] dark:bg-[#0A1F18] p-3 text-sm focus:outline-none focus:border-[#B5913D] dark:focus:border-[#DFBE6A]"
                />
              </div>

              {isTimeInQuietHours(timeHHMM, quietHours) && (
                <p className="text-xs text-[#8A5615] dark:text-[#F0C475] flex items-center gap-1.5">
                  <AlertTriangle className="w-4 h-4 shrink-0" />
                  ملاحظة: هذا الوقت يقع ضمن أوقات السكينة الحالية وسيُكتم صوته.
                </p>
              )}

              {formError && (
                <p className="text-xs font-semibold text-[#A33C2C] dark:text-[#F29C8E]">
                  {formError}
                </p>
              )}

              <div className="grid grid-cols-2 gap-2.5 pt-2">
                <button
                  type="button"
                  onClick={() => setEditorOpen(false)}
                  className="min-h-[44px] rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/25 text-sm font-semibold cursor-pointer"
                >
                  إلغاء
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] rounded-xl bg-[#1A2B25] text-[#F5F1E6] dark:bg-[#DFBE6A] dark:text-[#0A1F18] text-sm font-bold cursor-pointer"
                >
                  حفظ التذكير
                </button>
              </div>
            </motion.form>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
};
