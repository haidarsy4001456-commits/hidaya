import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  Bell,
  Check,
  ChevronLeft,
  Clock,
  Compass,
  MapPin,
  Menu,
  Moon,
  Sparkles,
  Sun,
  Sunrise,
  Sunset,
} from 'lucide-react';
import { useApp } from '../context/AppContext';
import { DEFAULT_PREFERENCES } from '../data/seedAthkar';
import { getCityById } from '../data/islamicCities';
import {
  calculateDailyPrayerTimes,
  computeNextPrayer,
  formatMinutesTo12Ar,
} from '../services/prayerEngine';
import { formatOfflineDateParts } from '../services/hijriDate';
import { formatDigits } from '../services/numerals';
import { formatLocalDateKey } from '../services/soundAndTts';
import {
  applyCachedTimingsToDaily,
  buildPrayerCacheKey,
  requestCurrentCoordinates,
} from '../services/onlinePrayerSync';
import { PrayerQiblaModal } from './PrayerQiblaModal';
import { SpiritualCompanionModal } from './SpiritualCompanionModal';
import {
  CompanionMoodId,
  SpiritualReflection,
  getMoodById,
  loadLastMood,
  loadSpiritualReflections,
} from '../data/spiritualCompanion';

function MosqueDomeIcon({ className = 'w-5 h-5' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.65"
      strokeLinecap="round"
      strokeLinejoin="round"
      className={className}
      aria-hidden="true"
    >
      <path d="M5 19h14" />
      <path d="M7 19v-4a5 5 0 0 1 10 0v4" />
      <path d="M12 10V7.5" />
      <path d="M10.8 6.3a1.6 1.6 0 1 0 2.4 0" />
      <path d="M4 19v-6.5l1.2-1.5 1.2 1.5V19" />
      <path d="M17.6 19v-6.5l1.2-1.5 1.2 1.5V19" />
    </svg>
  );
}

function HidayaWordmarkEmblem({ isDark }: { isDark: boolean }) {
  const goldStroke = isDark ? '#DFBE6A' : '#B5913D';
  const goldSoft = isDark ? '#F0D582' : '#C9A449';

  return (
    <div className="inline-flex items-center gap-2 select-none" dir="rtl">
      <svg
        viewBox="0 0 40 40"
        className="w-9 h-9 shrink-0"
        fill="none"
        aria-hidden="true"
      >
        <defs>
          <linearGradient id="hidaya-emblem-gold" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor={goldSoft} />
            <stop offset="100%" stopColor={goldStroke} />
          </linearGradient>
        </defs>
        {/* Crescent finial */}
        <path
          d="M20 4.5a2.1 2.1 0 1 0 0 4.2 1.7 1.7 0 1 1 0-4.2Z"
          fill="url(#hidaya-emblem-gold)"
        />
        {/* Mosque dome */}
        <path
          d="M11.5 23.5c0-6.2 4.3-11.2 8.5-13.2 4.2 2 8.5 7 8.5 13.2"
          stroke="url(#hidaya-emblem-gold)"
          strokeWidth="1.7"
          strokeLinecap="round"
        />
        <path
          d="M15.5 23.5c0-4.2 2.2-8.2 4.5-10.2 2.3 2 4.5 6 4.5 10.2"
          stroke="url(#hidaya-emblem-gold)"
          strokeWidth="1.15"
          strokeOpacity="0.65"
        />
        {/* Side miniature arches */}
        <path d="M8.5 24v-4.5M31.5 24v-4.5" stroke={goldStroke} strokeWidth="1.35" strokeLinecap="round" />
        {/* Open book base */}
        <path
          d="M6.5 26.5c4.5-1.2 9.2-.4 13.5 2.4 4.3-2.8 9-3.6 13.5-2.4v7c-4.5-1.2-9.2-.4-13.5 2.2-4.3-2.6-9-3.4-13.5-2.2v-7Z"
          stroke="url(#hidaya-emblem-gold)"
          strokeWidth="1.65"
          strokeLinejoin="round"
        />
        <path d="M20 28.8v6.8" stroke={goldStroke} strokeWidth="1.2" />
      </svg>

      <span
        className={`font-dhikr text-[28px] font-bold leading-none tracking-normal ${
          isDark ? 'text-[#EED078]' : 'text-[#1A2B25]'
        }`}
      >
        هُدَايَة
      </span>
    </div>
  );
}

function BeadedCounterIcon({ className = 'w-5 h-5' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      className={className}
      aria-hidden="true"
    >
      <circle cx="12" cy="4.2" r="1.45" fill="currentColor" />
      <circle cx="17.5" cy="6.5" r="1.4" fill="currentColor" />
      <circle cx="19.8" cy="12" r="1.45" fill="currentColor" />
      <circle cx="17.5" cy="17.5" r="1.4" fill="currentColor" />
      <circle cx="12" cy="19.8" r="1.45" fill="currentColor" />
      <circle cx="6.5" cy="17.5" r="1.4" fill="currentColor" />
      <circle cx="4.2" cy="12" r="1.45" fill="currentColor" />
      <circle cx="6.5" cy="6.5" r="1.4" fill="currentColor" />
    </svg>
  );
}

export const HomeScreen: React.FC = () => {
  const {
    preferences,
    prayerSyncStatus,
    onlinePrayerCache,
    morningProgress,
    eveningProgress,
    toggleTheme,
    setActiveRoute,
    setMenuOpen,
    prayerModalOpen,
    prayerModalTab,
    openPrayerModal,
    closePrayerModal,
    todayTotalCount,
    updatePrayerSettings,
    syncPrayerTimesNow,
    showToast,
  } = useApp();

  const [now, setNow] = useState<Date>(() => new Date());
  const [companionOpen, setCompanionOpen] = useState(false);
  const [companionMood, setCompanionMood] = useState<CompanionMoodId>(() => loadLastMood());
  const [reflections, setReflections] = useState<SpiritualReflection[]>(() =>
    loadSpiritualReflections()
  );

  // Live 1-second tick for exact next-prayer countdown
  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 1000);
    return () => window.clearInterval(timer);
  }, []);

  const isDark = preferences.themeMode === 'dark_emerald';
  const numeralStyle = preferences.numeralStyle ?? 'western';
  const prayerSettings = preferences.prayerSettings ?? DEFAULT_PREFERENCES.prayerSettings!;
  const city = useMemo(() => getCityById(prayerSettings.cityId), [prayerSettings.cityId]);
  const todayKey = formatLocalDateKey(now);

  const baseDailyPrayers = useMemo(
    () => calculateDailyPrayerTimes(city, now, undefined, prayerSettings.asrHanafi),
    [city, todayKey, prayerSettings.asrHanafi]
  );

  const expectedCacheKey = useMemo(() => {
    const lat = typeof prayerSettings.customLat === 'number' ? prayerSettings.customLat : city.lat;
    const lng = typeof prayerSettings.customLng === 'number' ? prayerSettings.customLng : city.lng;
    return buildPrayerCacheKey(todayKey, lat, lng, city.method, prayerSettings.asrHanafi);
  }, [todayKey, prayerSettings.customLat, prayerSettings.customLng, city, prayerSettings.asrHanafi]);

  const { daily: dailyPrayers, isUsingOnline } = useMemo(
    () =>
      prayerSettings.sourceMode === 'online'
        ? applyCachedTimingsToDaily(baseDailyPrayers, onlinePrayerCache, expectedCacheKey)
        : { daily: baseDailyPrayers, isUsingOnline: false },
    [prayerSettings.sourceMode, baseDailyPrayers, onlinePrayerCache, expectedCacheKey]
  );

  const nextInfo = useMemo(() => computeNextPrayer(dailyPrayers, now), [dailyPrayers, now]);
  const dateParts = useMemo(() => formatOfflineDateParts(now), [todayKey]);

  // Compute elapsed progress percentage between current (previous) prayer and next prayer
  const nextPrayerProgress = useMemo(() => {
    const startMin = nextInfo.current.minutesSinceMidnight;
    let endMin = nextInfo.next.minutesSinceMidnight;
    if (endMin <= startMin) endMin += 1440;
    let nowMin = now.getHours() * 60 + now.getMinutes() + now.getSeconds() / 60;
    if (nextInfo.isTomorrow && nowMin < startMin) {
      nowMin += 1440;
    } else if (endMin > 1440 && nowMin < startMin) {
      nowMin += 1440;
    }
    const span = Math.max(1, endMin - startMin);
    const ratio = (nowMin - startMin) / span;
    return Math.round(Math.max(4, Math.min(98, ratio * 100)));
  }, [nextInfo, now]);

  // 6-card prayer grid: الفجر، الشروق، الظهر، العصر، المغرب، العشاء
  const sixPrayerCards = useMemo(() => {
    const byKey = new Map(dailyPrayers.prayers.map((p) => [p.key, p]));
    const fajr = byKey.get('fajr')!;
    const dhuhr = byKey.get('dhuhr')!;
    const asr = byKey.get('asr')!;
    const maghrib = byKey.get('maghrib')!;
    const isha = byKey.get('isha')!;

    return [
      { key: 'fajr', label: fajr.labelAr, time: fajr.time12Ar, isActive: nextInfo.next.key === 'fajr' },
      {
        key: 'sunrise',
        label: 'الشروق',
        time: formatMinutesTo12Ar(dailyPrayers.sunriseMinutes),
        isActive: false,
      },
      { key: 'dhuhr', label: dhuhr.labelAr, time: dhuhr.time12Ar, isActive: nextInfo.next.key === 'dhuhr' },
      { key: 'asr', label: asr.labelAr, time: asr.time12Ar, isActive: nextInfo.next.key === 'asr' },
      {
        key: 'maghrib',
        label: maghrib.labelAr,
        time: maghrib.time12Ar,
        isActive: nextInfo.next.key === 'maghrib',
      },
      { key: 'isha', label: isha.labelAr, time: isha.time12Ar, isActive: nextInfo.next.key === 'isha' },
    ] as const;
  }, [dailyPrayers, nextInfo.next.key]);

  // Daily Wird progress based on daily Dhikr & Tasbih goal (no Quran tracking)
  const dailyGoal = Math.max(10, preferences.dailyDhikrGoal || 300);
  const wirdPercent = Math.min(100, Math.max(0, Math.round((todayTotalCount / dailyGoal) * 100)));
  const isWirdDone = todayTotalCount >= dailyGoal;

  // Combined Morning & Evening Athkar progress
  const combinedAthkarDone = morningProgress.completedItems + eveningProgress.completedItems;
  const combinedAthkarTotal = Math.max(1, morningProgress.totalItems + eveningProgress.totalItems);

  const locationDisplay = prayerSettings.customLocationLabel
    ? prayerSettings.customLocationLabel
    : `${dailyPrayers.city.nameAr}، ${dailyPrayers.city.countryAr}`;

  const requestNotificationPerm = () => {
    if (typeof Notification !== 'undefined' && Notification.permission === 'default') {
      Notification.requestPermission().catch(() => {});
    }
  };

  const renderPrayerIcon = (key: string, active: boolean) => {
    const colorClass = active
      ? isDark
        ? 'text-[#EED078]'
        : 'text-[#B5913D]'
      : isDark
      ? 'text-[#B8CFC6]'
      : 'text-[#31433D]';
    switch (key) {
      case 'fajr':
        return <MosqueDomeIcon className={`w-5 h-5 ${colorClass}`} />;
      case 'sunrise':
        return <Sunrise className={`w-5 h-5 ${colorClass}`} strokeWidth={1.65} />;
      case 'dhuhr':
        return <Sun className={`w-5 h-5 ${colorClass}`} strokeWidth={1.7} />;
      case 'asr':
        return <Clock className={`w-5 h-5 ${colorClass}`} strokeWidth={1.65} />;
      case 'maghrib':
        return <Sunset className={`w-5 h-5 ${colorClass}`} strokeWidth={1.65} />;
      default:
        return <Moon className={`w-5 h-5 ${colorClass}`} strokeWidth={1.65} />;
    }
  };

  return (
    <div
      className={`min-h-full pb-6 transition-colors duration-200 ${
        isDark ? 'bg-[#0A1F18] text-[#F5F1E6]' : 'bg-[#F7F6F0] text-[#1A2B25]'
      }`}
    >
      <div className="max-w-lg md:max-w-2xl mx-auto px-4 pt-safe">
        {/* 1. Header: Bell RIGHT | Centered «هداية» Logo + Emblem | Menu LEFT (RTL flex order) */}
        <header className="h-[68px] flex items-center justify-between gap-2 pt-2">
          {/* RTL start = Visual RIGHT: Notification Bell */}
          <button
            type="button"
            onClick={() => setActiveRoute('reminders')}
            aria-label="التنبيهات والتذكيرات"
            className={`relative w-10 h-10 rounded-xl flex items-center justify-center transition-colors cursor-pointer ${
              isDark
                ? 'text-[#DFBE6A] hover:bg-[#122E24]'
                : 'text-[#1A2B25] hover:bg-[#ECE8DB]'
            }`}
          >
            <Bell className="w-[21px] h-[21px]" strokeWidth={1.75} />
            {prayerSettings.alertsEnabled && (
              <span
                aria-hidden="true"
                className={`w-2 h-2 rounded-full absolute top-2.5 right-2.5 ${
                  isDark ? 'bg-[#EED078]' : 'bg-[#B5913D]'
                }`}
              />
            )}
          </button>

          {/* Center: Wordmark + dome/crescent/open book emblem */}
          <HidayaWordmarkEmblem isDark={isDark} />

          {/* RTL end = Visual LEFT: Side Menu Drawer Button */}
          <button
            type="button"
            onClick={() => setMenuOpen(true)}
            aria-label="القائمة الجانبية"
            className={`w-10 h-10 rounded-xl flex items-center justify-center transition-colors cursor-pointer ${
              isDark
                ? 'text-[#DFBE6A] hover:bg-[#122E24]'
                : 'text-[#1A2B25] hover:bg-[#ECE8DB]'
            }`}
          >
            <Menu className="w-[22px] h-[22px]" strokeWidth={1.75} />
          </button>
        </header>

        <div className="space-y-4 mt-1">
          {/* 2. Slim Location & Hijri/Gregorian Date Bar */}
          <button
            type="button"
            onClick={() => openPrayerModal('cities')}
            className={`w-full rounded-xl border px-3.5 py-2.5 flex items-center justify-center gap-2 text-[11.5px] transition-colors cursor-pointer ${
              isDark
                ? 'bg-[#122E24]/80 border-[#DFBE6A]/22 text-[#DCE8E3] hover:border-[#DFBE6A]/45'
                : 'bg-[#F0EDE3] border-[#E6DFCE] text-[#35443F] hover:border-[#C4A04B]/60'
            }`}
          >
            <MapPin
              className={`w-3.5 h-3.5 shrink-0 ${isDark ? 'text-[#DFBE6A]' : 'text-[#B5913D]'}`}
              strokeWidth={1.9}
            />
            <span className="font-semibold truncate max-w-[38%]">{locationDisplay}</span>
            <span aria-hidden="true" className="opacity-45 shrink-0">|</span>
            <span className="truncate">
              {dateParts.weekday} {formatDigits(dateParts.hijri || dateParts.gregorian, numeralStyle)}
              {dateParts.hijri && dateParts.gregorian ? (
                <span className="hidden sm:inline opacity-75">
                  {' '}· {formatDigits(dateParts.gregorian, numeralStyle)}
                </span>
              ) : null}
            </span>
          </button>

          {/* 3. Next Prayer Hero Card with Gold Border, Countdown, Progress Bar & Minaret Silhouette */}
          <button
            type="button"
            onClick={() => openPrayerModal('prayers')}
            className={`relative w-full overflow-hidden rounded-2xl border-[1.5px] px-5 py-4.5 text-center transition-colors cursor-pointer ${
              isDark
                ? 'bg-gradient-to-b from-[#15362A] to-[#0D251C] border-[#DFBE6A] shadow-[0_0_24px_-8px_rgba(223,190,106,0.38)]'
                : 'bg-[#FFFFFF] border-[#C4A04B] shadow-[0_10px_26px_-18px_rgba(26,43,37,0.22)]'
            }`}
          >
            {/* Subtle decorative minaret & dome silhouette on the visual left edge */}
            <svg
              viewBox="0 0 110 120"
              fill="currentColor"
              aria-hidden="true"
              className={`pointer-events-none absolute -bottom-1 left-2 w-24 h-24 ${
                isDark ? 'text-[#DFBE6A]/[0.09]' : 'text-[#B5913D]/[0.10]'
              }`}
            >
              {/* Tall slender minaret */}
              <path d="M22 120V44l4-10 4 10v76H22Z" />
              <rect x="20" y="54" width="12" height="3.5" rx="1" />
              <circle cx="26" cy="30" r="2.2" />
              {/* Main dome */}
              <path d="M40 120V86c0-18 14-31 24-35 10 4 24 17 24 35v34H40Z" />
              <path d="M64 51v-8" stroke="currentColor" strokeWidth="2" />
              {/* Second small minaret */}
              <path d="M94 120V60l3-8 3 8v60h-6Z" />
            </svg>

            <div className="relative z-10 flex flex-col items-center gap-1.5">
              <div className="flex items-center gap-2 text-[13px] font-semibold">
                <span className={isDark ? 'text-[#DCE8E3]' : 'text-[#31433D]'}>
                  الصلاة القادمة: <strong className={isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'}>{nextInfo.next.labelAr}</strong>
                </span>
                <span
                  aria-hidden="true"
                  className={`w-1 h-1 rounded-full ${isDark ? 'bg-[#DFBE6A]/65' : 'bg-[#B5913D]/65'}`}
                />
                <span
                  className={`text-[10.5px] font-medium ${
                    isDark ? 'text-[#DFBE6A]/90' : 'text-[#9A782D]'
                  }`}
                >
                  {isUsingOnline ? 'أونلاين' : 'أوفلاين'}
                </span>
              </div>

              <div
                dir="ltr"
                className={`font-mono-tabular text-[34px] sm:text-[38px] font-bold leading-tight tracking-tight ${
                  isDark ? 'text-[#EED078]' : 'text-[#1A2B25]'
                }`}
              >
                {formatDigits(nextInfo.remainingFormatted, numeralStyle)}
              </div>

              {/* Elapsed-time golden progress bar */}
              <div className="w-full max-w-[260px] mt-1.5 space-y-1">
                <div
                  className={`w-full h-1.5 rounded-full overflow-hidden ${
                    isDark ? 'bg-[#081711]' : 'bg-[#EBE7DB]'
                  }`}
                  dir="rtl"
                >
                  <div
                    className={`h-full rounded-full transition-all duration-500 ${
                      isDark
                        ? 'bg-gradient-to-l from-[#B5913D] to-[#F0D582]'
                        : 'bg-gradient-to-l from-[#9C7934] to-[#D4B059]'
                    }`}
                    style={{ width: `${nextPrayerProgress}%` }}
                  />
                </div>
                <div
                  className={`flex items-center justify-between text-[10px] ${
                    isDark ? 'text-[#9EB5AC]' : 'text-[#6A7570]'
                  }`}
                >
                  <span>من {nextInfo.current.labelAr}</span>
                  <span dir="ltr" className="font-mono-tabular">
                    {formatDigits(nextInfo.next.time12Ar, numeralStyle)}
                  </span>
                </div>
              </div>
            </div>
          </button>

          {/* 4. Prayer Times 3×2 Grid (6 cards: الفجر، الشروق، الظهر، العصر، المغرب، العشاء) */}
          <section aria-label="مواقيت الصلاة" className="space-y-2.5">
            <h2
              className={`text-[14px] font-bold px-0.5 ${
                isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
              }`}
            >
              الصلوات
            </h2>

            <div className="grid grid-cols-3 gap-2.5">
              {sixPrayerCards.map((item) => {
                const active = item.isActive;
                return (
                  <button
                    key={item.key}
                    type="button"
                    onClick={() => openPrayerModal('prayers')}
                    className={`rounded-2xl border px-2.5 py-3 flex flex-col items-center justify-center gap-1.5 text-center transition-colors cursor-pointer ${
                      active
                        ? isDark
                          ? 'bg-gradient-to-b from-[#1A3F32] to-[#112C22] border-[1.5px] border-[#DFBE6A] shadow-[0_0_16px_-6px_rgba(223,190,106,0.4)]'
                          : 'bg-[#FCF9F0] border-[1.5px] border-[#C4A04B] shadow-[0_6px_16px_-12px_rgba(181,145,61,0.45)]'
                        : isDark
                        ? 'bg-gradient-to-b from-[#122E24] to-[#0D251C] border-[#DFBE6A]/18 hover:border-[#DFBE6A]/40'
                        : 'bg-[#FFFFFF] border-[#E6DFCE] hover:border-[#C4A04B]/55'
                    }`}
                  >
                    {renderPrayerIcon(item.key, active)}
                    <span
                      className={`text-[12.5px] font-bold leading-none mt-0.5 ${
                        active
                          ? isDark
                            ? 'text-[#F5F1E6]'
                            : 'text-[#1A2B25]'
                          : isDark
                          ? 'text-[#DCE8E3]'
                          : 'text-[#24352F]'
                      }`}
                    >
                      {item.label}
                    </span>
                    <span
                      dir="ltr"
                      className={`text-[11px] font-mono-tabular font-semibold leading-none whitespace-nowrap ${
                        active
                          ? isDark
                            ? 'text-[#EED078]'
                            : 'text-[#9C7934]'
                          : isDark
                          ? 'text-[#9EB5AC]'
                          : 'text-[#64706A]'
                      }`}
                    >
                      {formatDigits(item.time, numeralStyle)}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>

          {/* 5. Daily Wird & Morning/Evening Athkar Section */}
          <section aria-label="الورد اليومي والأذكار" className="space-y-2.5">
            <h2
              className={`text-[14px] font-bold px-0.5 ${
                isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
              }`}
            >
              الورد اليومي
            </h2>

            {/* Daily Dhikr Wird Card */}
            <button
              type="button"
              onClick={() => setActiveRoute('counter')}
              className={`w-full rounded-2xl border px-3.5 py-3 flex items-center gap-3 transition-colors cursor-pointer text-right ${
                isDark
                  ? 'bg-gradient-to-b from-[#122E24] to-[#0D251C] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/45'
                  : 'bg-[#FFFFFF] border-[#E6DFCE] hover:border-[#C4A04B]/60'
              }`}
            >
              {/* Status & Tasbih Icon Column (RTL start = right side) */}
              <div className="flex flex-col items-center gap-2 shrink-0">
                <BeadedCounterIcon
                  className={`w-[18px] h-[18px] ${
                    isDark ? 'text-[#DFBE6A]' : 'text-[#B5913D]'
                  }`}
                />
                <span
                  aria-hidden="true"
                  className={`w-5 h-5 rounded-md border flex items-center justify-center transition-colors ${
                    isWirdDone
                      ? isDark
                        ? 'bg-[#DFBE6A] border-[#DFBE6A] text-[#0A1F18]'
                        : 'bg-[#1A2B25] border-[#1A2B25] text-[#FFFFFF]'
                      : isDark
                      ? 'border-[#DFBE6A]/55 bg-transparent'
                      : 'border-[#C4A04B]/70 bg-transparent'
                  }`}
                >
                  {isWirdDone && <Check className="w-3.5 h-3.5" strokeWidth={2.8} />}
                </span>
              </div>

              {/* Main Progress & Daily Dhikr Goal Info */}
              <div className="flex-1 min-w-0 space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span
                    className={`text-[13px] font-bold truncate ${
                      isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
                    }`}
                  >
                    الورد اليومي: {formatDigits(wirdPercent, numeralStyle)}%
                  </span>
                </div>

                {/* Golden Progress Bar */}
                <div
                  className={`w-full h-2 rounded-full overflow-hidden ${
                    isDark ? 'bg-[#081711]' : 'bg-[#EBE7DB]'
                  }`}
                >
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${
                      isDark
                        ? 'bg-gradient-to-l from-[#B5913D] to-[#F0D582]'
                        : 'bg-gradient-to-l from-[#1A2B25] to-[#B5913D]'
                    }`}
                    style={{ width: `${wirdPercent}%` }}
                  />
                </div>

                <div
                  className={`text-[11.5px] font-medium truncate ${
                    isDark ? 'text-[#A9C0B7]' : 'text-[#5A6762]'
                  }`}
                >
                  تسبيح اليوم: {formatDigits(todayTotalCount, numeralStyle)} من{' '}
                  {formatDigits(dailyGoal, numeralStyle)} ذكر
                </div>
              </div>

              {/* Chevron (RTL end = left side) */}
              <ChevronLeft
                className={`w-4 h-4 shrink-0 ${isDark ? 'text-[#9EB5AC]' : 'text-[#7A847F]'}`}
                strokeWidth={2}
              />
            </button>

            {/* Morning & Evening Athkar Card */}
            <button
              type="button"
              onClick={() => setActiveRoute('athkar')}
              className={`w-full rounded-2xl border px-3.5 py-3 flex items-center justify-between gap-3 transition-colors cursor-pointer ${
                isDark
                  ? 'bg-gradient-to-b from-[#122E24] to-[#0D251C] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/45'
                  : 'bg-[#FFFFFF] border-[#E6DFCE] hover:border-[#C4A04B]/60'
              }`}
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <Sun
                  className={`w-5 h-5 shrink-0 ${
                    isDark ? 'text-[#DFBE6A]' : 'text-[#B5913D]'
                  }`}
                  strokeWidth={1.75}
                />
                <span
                  className={`text-[13px] font-bold truncate ${
                    isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
                  }`}
                >
                  أذكار الصباح والمساء
                </span>
              </div>
              <span
                dir="ltr"
                className={`text-[12px] font-mono-tabular font-semibold shrink-0 ${
                  isDark ? 'text-[#EED078]' : 'text-[#5A6762]'
                }`}
              >
                {formatDigits(combinedAthkarDone, numeralStyle)} / {formatDigits(combinedAthkarTotal, numeralStyle)}
              </span>
            </button>

            {/* Offline Spiritual Companion Entry Card */}
            <button
              type="button"
              onClick={() => setCompanionOpen(true)}
              className={`w-full rounded-2xl border px-3.5 py-2.5 flex items-center justify-between gap-3 transition-colors cursor-pointer text-right ${
                isDark
                  ? 'bg-gradient-to-b from-[#122E24] to-[#0D251C] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/45'
                  : 'bg-[#FFFFFF] border-[#E6DFCE] hover:border-[#C4A04B]/60'
              }`}
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <Sparkles
                  className={`w-[18px] h-[18px] shrink-0 ${
                    isDark ? 'text-[#DFBE6A]' : 'text-[#B5913D]'
                  }`}
                  strokeWidth={1.75}
                />
                <div className="min-w-0">
                  <div
                    className={`text-[13px] font-bold leading-snug truncate ${
                      isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
                    }`}
                  >
                    الرفيق الروحاني
                  </div>
                  <div
                    className={`text-[11px] truncate ${
                      isDark ? 'text-[#9EB5AC]' : 'text-[#5A6762]'
                    }`}
                  >
                    {getMoodById(companionMood).labelAr} ·{' '}
                    {reflections.length > 0
                      ? `تأملات محفوظة (${formatDigits(reflections.length, numeralStyle)})`
                      : 'ذكر ودعاء هادئ حسب حالتك'}
                  </div>
                </div>
              </div>
              <ChevronLeft
                className={`w-4 h-4 shrink-0 ${isDark ? 'text-[#9EB5AC]' : 'text-[#7A847F]'}`}
                strokeWidth={2}
              />
            </button>

            {/* Quick Icons Row beneath Athkar Card */}
            <div className="grid grid-cols-5 gap-2 pt-0.5">
              {[
                {
                  key: 'counter',
                  label: 'المسبحة',
                  icon: BeadedCounterIcon,
                  onClick: () => setActiveRoute('counter'),
                },
                {
                  key: 'salawat',
                  label: 'التنبيهات',
                  icon: Bell,
                  onClick: () => setActiveRoute('reminders'),
                },
                {
                  key: 'qibla',
                  label: 'القبلة',
                  icon: Compass,
                  onClick: () => openPrayerModal('qibla'),
                },
                {
                  key: 'stats',
                  label: 'الإحصائيات',
                  icon: BarChart3,
                  onClick: () => setActiveRoute('stats'),
                },
                {
                  key: 'theme',
                  label: isDark ? 'نهاري' : 'ليلي',
                  icon: isDark ? Sun : Moon,
                  onClick: toggleTheme,
                },
              ].map((shortcut) => {
                const Icon = shortcut.icon;
                return (
                  <button
                    key={shortcut.key}
                    type="button"
                    onClick={shortcut.onClick}
                    className={`rounded-xl border py-2.5 px-1 flex flex-col items-center justify-center gap-1 transition-colors cursor-pointer ${
                      isDark
                        ? 'bg-[#122E24]/85 border-[#DFBE6A]/18 text-[#DCE8E3] hover:border-[#DFBE6A]/45'
                        : 'bg-[#FFFFFF] border-[#E6DFCE] text-[#31433D] hover:border-[#C4A04B]/55'
                    }`}
                  >
                    <Icon
                      className={`w-[18px] h-[18px] ${
                        isDark ? 'text-[#DFBE6A]' : 'text-[#B5913D]'
                      }`}
                    />
                    <span className="text-[10px] font-semibold leading-none whitespace-nowrap">
                      {shortcut.label}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>
        </div>
      </div>

      {/* Online / Offline Prayer Times, Arab/Islamic Cities & Qibla Compass Modal */}
      <PrayerQiblaModal
        open={prayerModalOpen}
        initialTab={prayerModalTab}
        onClose={closePrayerModal}
        daily={dailyPrayers}
        nextInfo={nextInfo}
        settings={prayerSettings}
        numeralStyle={numeralStyle}
        syncStatus={prayerSyncStatus}
        isUsingOnline={isUsingOnline}
        onSelectCity={(cityId) => {
          updatePrayerSettings({
            cityId,
            customLat: null,
            customLng: null,
            customLocationLabel: null,
          });
          if (prayerSettings.sourceMode === 'online') {
            void syncPrayerTimesNow({
              cityId,
              customLat: null,
              customLng: null,
              customLocationLabel: null,
            });
          }
        }}
        onChangeSourceMode={(sourceMode) => {
          updatePrayerSettings({ sourceMode });
          if (sourceMode === 'online') {
            void syncPrayerTimesNow({ sourceMode: 'online' });
          } else {
            showToast('تم التحويل إلى الحساب الفلكي أوفلاين.', 'info');
          }
        }}
        onSyncNow={() => {
          void syncPrayerTimesNow({ sourceMode: 'online' });
        }}
        onUseCurrentLocation={async () => {
          showToast('جاري تحديد موقعك الحالي...', 'info');
          const coords = await requestCurrentCoordinates();
          if (!coords) {
            showToast('تعذّر الوصول للموقع — اختر مدينتك من القائمة.', 'warning');
            return;
          }
          const patch = {
            sourceMode: 'online' as const,
            customLat: coords.lat,
            customLng: coords.lng,
            customLocationLabel: 'موقعي الحالي',
          };
          updatePrayerSettings(patch);
          void syncPrayerTimesNow(patch);
        }}
        onToggleMasterAlerts={(alertsEnabled) => updatePrayerSettings({ alertsEnabled })}
        onTogglePrayerAlert={(key, val) =>
          updatePrayerSettings({
            perPrayerEnabled: {
              ...prayerSettings.perPrayerEnabled,
              [key]: val,
            },
          })
        }
        onToggleHanafi={(asrHanafi) => {
          updatePrayerSettings({ asrHanafi });
          if (prayerSettings.sourceMode === 'online') {
            void syncPrayerTimesNow({ asrHanafi });
          }
        }}
        onRequestBrowserPermission={requestNotificationPerm}
      />

      {/* Offline Spiritual Companion Modal */}
      <SpiritualCompanionModal
        open={companionOpen}
        isDark={isDark}
        numeralStyle={numeralStyle}
        mood={companionMood}
        reflections={reflections}
        onMoodChange={setCompanionMood}
        onReflectionsChange={setReflections}
        onClose={() => setCompanionOpen(false)}
        onNotify={(msg, tone) => showToast(msg, tone)}
      />
    </div>
  );
};
