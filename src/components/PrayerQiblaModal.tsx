import React, { useEffect, useMemo, useState } from 'react';
import { Bell, BellOff, Compass, LocateFixed, MapPin, RefreshCw, Search, Wifi, WifiOff, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { ISLAMIC_CITIES, PRAYER_CALC_METHODS, type IslamicCity } from '../data/islamicCities';
import type { DailyPrayerTimes, NextPrayerInfo, PrayerKey } from '../services/prayerEngine';
import type { NumeralStyle, PrayerSettingsConfig, PrayerSourceMode, PrayerSyncStatus } from '../types/hidaya';
import { formatDigits } from '../services/numerals';

interface PrayerQiblaModalProps {
  open: boolean;
  initialTab?: 'prayers' | 'qibla' | 'cities';
  onClose: () => void;
  daily: DailyPrayerTimes;
  nextInfo: NextPrayerInfo;
  settings: PrayerSettingsConfig;
  numeralStyle: NumeralStyle;
  syncStatus: PrayerSyncStatus;
  isUsingOnline: boolean;
  onSelectCity: (cityId: string) => void;
  onChangeSourceMode: (mode: PrayerSourceMode) => void;
  onSyncNow: () => void;
  onUseCurrentLocation: () => void;
  onToggleMasterAlerts: (enabled: boolean) => void;
  onTogglePrayerAlert: (key: PrayerKey, enabled: boolean) => void;
  onToggleHanafi: (hanafi: boolean) => void;
  onRequestBrowserPermission?: () => void;
}

export const PrayerQiblaModal: React.FC<PrayerQiblaModalProps> = ({
  open,
  initialTab = 'prayers',
  onClose,
  daily,
  nextInfo,
  settings,
  numeralStyle,
  syncStatus,
  isUsingOnline,
  onSelectCity,
  onChangeSourceMode,
  onSyncNow,
  onUseCurrentLocation,
  onToggleMasterAlerts,
  onTogglePrayerAlert,
  onToggleHanafi,
  onRequestBrowserPermission,
}) => {
  const [tab, setTab] = useState<'prayers' | 'qibla' | 'cities'>(initialTab);
  const [query, setQuery] = useState('');
  const [heading, setHeading] = useState<number | null>(null);

  useEffect(() => {
    if (open) {
      setTab(initialTab);
    }
  }, [open, initialTab]);

  useEffect(() => {
    if (!open || tab !== 'qibla') return;
    const onOrientation = (ev: DeviceOrientationEvent) => {
      const webkitHeading = (ev as DeviceOrientationEvent & { webkitCompassHeading?: number })
        .webkitCompassHeading;
      if (typeof webkitHeading === 'number' && Number.isFinite(webkitHeading)) {
        setHeading(webkitHeading);
      } else if (typeof ev.alpha === 'number' && Number.isFinite(ev.alpha)) {
        setHeading((360 - ev.alpha) % 360);
      }
    };
    window.addEventListener('deviceorientation', onOrientation, true);
    return () => window.removeEventListener('deviceorientation', onOrientation, true);
  }, [open, tab]);

  const filteredCities = useMemo<IslamicCity[]>(() => {
    const q = query.trim().toLowerCase();
    if (!q) return ISLAMIC_CITIES;
    return ISLAMIC_CITIES.filter(
      (c) =>
        c.nameAr.includes(q) ||
        c.countryAr.includes(q) ||
        c.id.toLowerCase().includes(q)
    );
  }, [query]);

  const needleRotation =
    heading != null
      ? (daily.qiblaBearingDeg - heading + 360) % 360
      : daily.qiblaBearingDeg;

  const isAligned =
    heading != null &&
    (Math.abs(((daily.qiblaBearingDeg - heading + 540) % 360) - 180) > 170);

  const method = PRAYER_CALC_METHODS[daily.city.method];

  return (
    <AnimatePresence>
      {open && (
        <div
          className="fixed inset-0 z-50 flex items-end md:items-center justify-center p-0 md:p-4"
          role="dialog"
          aria-modal="true"
          aria-label="مواقيت الصلاة واتجاه القبلة"
        >
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
            className="absolute inset-0 bg-[#05120D]/75"
          />

          <motion.div
            initial={{ y: 32, opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: 24, opacity: 0 }}
            transition={{ duration: 0.16 }}
            className="relative w-full md:max-w-lg max-h-[86vh] bg-[#FAF7F0] dark:bg-[#0B231B] rounded-t-3xl md:rounded-2xl border border-[#D5B45C]/45 flex flex-col overflow-hidden text-[#1C2623] dark:text-[#FBF7EE]"
          >
            {/* Header */}
            <div className="px-4 py-3 border-b border-[#0F3F33]/10 dark:border-[#D5B45C]/25 flex items-center justify-between bg-[#0F3F33] text-[#FBF7EE]">
              <div>
                <h2 className="text-[14px] font-bold text-[#F2D98A]">
                  مواقيت الصلاة والقبلة
                </h2>
                <p className="text-[11px] text-[#DCE7E1] flex items-center gap-1 mt-0.5">
                  <MapPin className="w-3 h-3 text-[#E5C56B]" />
                  {daily.city.nameAr} · {daily.city.countryAr}
                </p>
              </div>
              <button
                type="button"
                onClick={onClose}
                aria-label="إغلاق"
                className="w-9 h-9 rounded-xl flex items-center justify-center hover:bg-white/10 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Tabs */}
            <div className="px-3 pt-2.5 pb-2 grid grid-cols-3 gap-1.5 border-b border-[#0F3F33]/10 dark:border-[#D5B45C]/20">
              {(
                [
                  { id: 'prayers', label: 'المواقيت والتنبيه' },
                  { id: 'qibla', label: 'بوصلة القبلة' },
                  { id: 'cities', label: 'اختيار المدينة' },
                ] as const
              ).map((t) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setTab(t.id)}
                  className={`min-h-[34px] rounded-xl text-[11px] font-bold transition-colors cursor-pointer ${
                    tab === t.id
                      ? 'bg-[#0F3F33] text-[#F8F3E6] dark:bg-[#D5B45C] dark:text-[#0B2019]'
                      : 'bg-[#ECE6D6]/70 dark:bg-[#14352A] text-[#4C5C57] dark:text-[#D5E1DC]'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>

            {/* Body */}
            <div className="overflow-y-auto p-4 space-y-3">
              {tab === 'prayers' && (
                <>
                  {/* Online / Offline Prayer Source Switch */}
                  <div className="rounded-xl p-3 border border-[#D5B45C]/40 bg-[#FFFFFF] dark:bg-[#0F2F24] space-y-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <div className="text-[11.5px] font-bold flex items-center gap-1.5">
                        {isUsingOnline ? (
                          <Wifi className="w-3.5 h-3.5 text-[#147A57] dark:text-[#7CE0B6]" />
                        ) : (
                          <WifiOff className="w-3.5 h-3.5 text-[#8C6C2D] dark:text-[#E9D28A]" />
                        )}
                        <span>مصدر مواقيت الصلاة</span>
                      </div>
                      <div className="flex items-center p-0.5 rounded-lg bg-[#ECE6D6] dark:bg-[#092018]">
                        <button
                          type="button"
                          onClick={() => onChangeSourceMode('offline')}
                          className={`px-2.5 py-1 rounded-md text-[10.5px] font-bold transition-colors cursor-pointer ${
                            (settings.sourceMode ?? 'offline') === 'offline'
                              ? 'bg-[#0F3F33] text-[#FBF7EE] dark:bg-[#D5B45C] dark:text-[#0B2019]'
                              : 'text-[#56635E] dark:text-[#A8BCB4]'
                          }`}
                        >
                          أوفلاين
                        </button>
                        <button
                          type="button"
                          onClick={() => onChangeSourceMode('online')}
                          className={`px-2.5 py-1 rounded-md text-[10.5px] font-bold transition-colors cursor-pointer ${
                            settings.sourceMode === 'online'
                              ? 'bg-[#0F3F33] text-[#FBF7EE] dark:bg-[#D5B45C] dark:text-[#0B2019]'
                              : 'text-[#56635E] dark:text-[#A8BCB4]'
                          }`}
                        >
                          أونلاين
                        </button>
                      </div>
                    </div>

                    <div className="flex items-center justify-between gap-2 text-[10.5px]">
                      <span className="text-[#56635E] dark:text-[#B9CBC3]">
                        {syncStatus === 'syncing'
                          ? 'جاري تحديث المواقيت من الخادم...'
                          : isUsingOnline
                          ? `محدّث أونلاين (${method.labelAr})`
                          : syncStatus === 'offline_fallback'
                          ? 'لا يوجد اتصال — حساب فلكي أوفلاين'
                          : `حساب فلكي محلي أوفلاين (${method.labelAr})`}
                      </span>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <button
                          type="button"
                          disabled={syncStatus === 'syncing'}
                          onClick={onSyncNow}
                          className="inline-flex items-center gap-1 px-2 py-1 rounded-lg border border-[#D5B45C]/50 text-[#0F3F33] dark:text-[#F2D98A] font-semibold hover:bg-[#D5B45C]/12 disabled:opacity-50 cursor-pointer"
                        >
                          <RefreshCw className={`w-3 h-3 ${syncStatus === 'syncing' ? 'animate-spin' : ''}`} />
                          تحديث
                        </button>
                        <button
                          type="button"
                          disabled={syncStatus === 'syncing'}
                          onClick={onUseCurrentLocation}
                          title="استخدام موقعي الحالي (GPS)"
                          className="inline-flex items-center gap-1 px-2 py-1 rounded-lg border border-[#0F3F33]/18 dark:border-[#D5B45C]/35 text-[#4C5C57] dark:text-[#D5E1DC] font-semibold hover:bg-[#ECE6D6]/70 dark:hover:bg-[#173F32] disabled:opacity-50 cursor-pointer"
                        >
                          <LocateFixed className="w-3 h-3" />
                          موقعي
                        </button>
                      </div>
                    </div>
                  </div>

                  <div className="rounded-xl p-3 border border-[#D5B45C]/35 bg-[#FFFFFF] dark:bg-[#0F2F24] flex items-center justify-between gap-2">
                    <div>
                      <div className="text-[11px] text-[#56635E] dark:text-[#B9CBC3]">
                        الصلاة القادمة: <strong className="text-[#0F3F33] dark:text-[#F2D98A]">{nextInfo.next.labelAr}</strong>
                      </div>
                      <div className="text-[10px] text-[#7A8580] dark:text-[#9CB0A8] mt-0.5">
                        {isUsingOnline ? 'توقيت دقيق متزامن أونلاين (محفوظ محلياً)' : 'توقيت فلكي يعمل بدون إنترنت'}
                      </div>
                    </div>
                    <span
                      dir="ltr"
                      className="text-[14px] font-mono-tabular font-bold text-[#0F3F33] dark:text-[#FBF7EE]"
                    >
                      {formatDigits(nextInfo.remainingFormatted, numeralStyle)}
                    </span>
                  </div>

                  {/* Master Alert Toggle */}
                  <div className="flex items-center justify-between rounded-xl px-3 py-2.5 border border-[#0F3F33]/12 dark:border-[#D5B45C]/25 bg-[#FFFFFF] dark:bg-[#0F2F24]">
                    <div className="flex items-center gap-2">
                      {settings.alertsEnabled ? (
                        <Bell className="w-4 h-4 text-[#C89F3F]" />
                      ) : (
                        <BellOff className="w-4 h-4 text-[#7A8580]" />
                      )}
                      <div>
                        <div className="text-[12px] font-bold">التنبيه عند دخول وقت الصلاة</div>
                        <div className="text-[10px] text-[#56635E] dark:text-[#A5B8B0]">
                          تذكير محلي تلقائي حسب المدينة المختارة
                        </div>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        const next = !settings.alertsEnabled;
                        onToggleMasterAlerts(next);
                        if (next) onRequestBrowserPermission?.();
                      }}
                      className={`px-3 py-1 rounded-full text-[11px] font-bold cursor-pointer ${
                        settings.alertsEnabled
                          ? 'bg-[#0F3F33] text-[#FBF7EE] dark:bg-[#D5B45C] dark:text-[#0B2019]'
                          : 'bg-[#E5DFD0] text-[#56635E] dark:bg-[#193F32] dark:text-[#B5C6BF]'
                      }`}
                    >
                      {settings.alertsEnabled ? 'مفعّل' : 'متوقف'}
                    </button>
                  </div>

                  {/* 5 Prayers List */}
                  <div className="space-y-1.5">
                    {daily.prayers.map((p, idx) => {
                      const isNext = idx === nextInfo.activeIndex;
                      const alertOn = settings.perPrayerEnabled[p.key];
                      return (
                        <div
                          key={p.key}
                          className={`rounded-xl px-3.5 py-2.5 border flex items-center justify-between ${
                            isNext
                              ? 'border-[#D5B45C] bg-[#0F3F33]/8 dark:bg-[#1A4A3A]'
                              : 'border-[#0F3F33]/10 dark:border-[#D5B45C]/18 bg-[#FFFFFF] dark:bg-[#0F2F24]'
                          }`}
                        >
                          <div className="flex items-center gap-2.5">
                            <span
                              className={`w-2.5 h-2.5 rounded-full ${
                                isNext ? 'bg-[#D5B45C]' : 'bg-[#0F3F33]/25 dark:bg-white/25'
                              }`}
                            />
                            <span className="text-[13px] font-bold">{p.labelAr}</span>
                            {isNext && (
                              <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#D5B45C]/25 text-[#8C6C2D] dark:text-[#F2D98A]">
                                القادمة
                              </span>
                            )}
                          </div>
                          <div className="flex items-center gap-3">
                            <span
                              dir="ltr"
                              className="text-[12px] font-mono-tabular font-bold text-[#0F3F33] dark:text-[#FBF7EE]"
                            >
                              {formatDigits(p.time12Ar, numeralStyle)}
                            </span>
                            <button
                              type="button"
                              disabled={!settings.alertsEnabled}
                              onClick={() => onTogglePrayerAlert(p.key, !alertOn)}
                              aria-label={`تنبيه صلاة ${p.labelAr}`}
                              className={`w-8 h-8 rounded-lg flex items-center justify-center border cursor-pointer disabled:opacity-35 ${
                                alertOn && settings.alertsEnabled
                                  ? 'border-[#D5B45C]/70 text-[#C89F3F] bg-[#D5B45C]/12'
                                  : 'border-[#0F3F33]/15 dark:border-white/15 text-[#7A8580]'
                              }`}
                            >
                              {alertOn ? <Bell className="w-3.5 h-3.5" /> : <BellOff className="w-3.5 h-3.5" />}
                            </button>
                          </div>
                        </div>
                      );
                    })}
                  </div>

                  {/* Asr Madhab Toggle */}
                  <div className="flex items-center justify-between pt-1 text-[11px] text-[#56635E] dark:text-[#A5B8B0]">
                    <span>حساب العصر: {settings.asrHanafi ? 'الحنفي' : 'الجمهور (الشافعي/المالكي/الحنبلي)'}</span>
                    <button
                      type="button"
                      onClick={() => onToggleHanafi(!settings.asrHanafi)}
                      className="text-[#0F3F33] dark:text-[#E9D28A] font-bold underline cursor-pointer"
                    >
                      تبديل
                    </button>
                  </div>
                </>
              )}

              {tab === 'qibla' && (
                <div className="flex flex-col items-center gap-3 py-3 text-center">
                  <div className="text-[12px] font-semibold text-[#56635E] dark:text-[#C5D5CE]">
                    اتجاه الكعبة المشرفة من <strong>{daily.city.nameAr}</strong>
                  </div>

                  <div className="relative w-52 h-52 rounded-full border-2 border-[#D5B45C] bg-[radial-gradient(circle_at_50%_30%,#1B5240_0%,#0C2A20_65%,#071913_100%)] shadow-[0_14px_30px_-10px_rgba(0,0,0,0.5)] flex items-center justify-center">
                    <span className="absolute top-2.5 text-[11px] font-bold text-[#F2D98A]">N</span>
                    <span className="absolute bottom-2.5 text-[11px] font-semibold text-[#A5B8B0]">S</span>
                    <span className="absolute right-3 text-[11px] font-semibold text-[#A5B8B0]">E</span>
                    <span className="absolute left-3 text-[11px] font-semibold text-[#A5B8B0]">W</span>

                    {/* Needle */}
                    <svg
                      viewBox="0 0 120 120"
                      className="w-36 h-36 transition-transform duration-200 ease-out"
                      style={{ transform: `rotate(${needleRotation}deg)` }}
                      aria-hidden="true"
                    >
                      <polygon points="60,12 69,62 60,55 51,62" fill="#E5584B" />
                      <polygon points="60,108 69,62 60,55 51,62" fill="#DCE5E1" opacity="0.88" />
                      <circle cx="60" cy="60" r="7" fill="#E9D28A" stroke="#0B2019" strokeWidth="2" />
                    </svg>
                  </div>

                  <div className="flex items-center gap-2">
                    <Compass className="w-4 h-4 text-[#C89F3F]" />
                    <span
                      dir="ltr"
                      className="text-[20px] font-mono-tabular font-bold text-[#0F3F33] dark:text-[#FBF7EE]"
                    >
                      {formatDigits(daily.qiblaBearingDeg, numeralStyle)}°
                    </span>
                    <span className="text-[11px] text-[#56635E] dark:text-[#B9CBC3]">
                      من الشمال الحقيقي
                    </span>
                  </div>

                  <p className="text-[11px] text-[#56635E] dark:text-[#A5B8B0] max-w-xs leading-relaxed">
                    {isAligned
                      ? 'أنت الآن متجه نحو القبلة بإذن الله.'
                      : heading != null
                      ? 'أدر الهاتف حتى يشير السهم الأحمر للأعلى.'
                      : 'اضبط وجهتك بزاوية القبلة الموضحة أعلاه من الشمال الحقيقي.'}
                  </p>
                </div>
              )}

              {tab === 'cities' && (
                <div className="space-y-2.5">
                  <div className="relative">
                    <Search className="w-4 h-4 text-[#7A8580] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="text"
                      value={query}
                      onChange={(e) => setQuery(e.target.value)}
                      placeholder="ابحث عن مدينة أو دولة..."
                      className="w-full min-h-[38px] pr-9 pl-3 rounded-xl border border-[#0F3F33]/15 dark:border-[#D5B45C]/30 bg-[#FFFFFF] dark:bg-[#0F2F24] text-[12px] outline-none focus:border-[#D5B45C]"
                    />
                  </div>
                  <div className="max-h-[300px] overflow-y-auto space-y-1.5">
                    {filteredCities.map((city) => {
                      const active = city.id === daily.city.id;
                      return (
                        <button
                          key={city.id}
                          type="button"
                          onClick={() => {
                            onSelectCity(city.id);
                            setTab('prayers');
                          }}
                          className={`w-full text-right px-3.5 py-2.5 rounded-xl border flex items-center justify-between cursor-pointer ${
                            active
                              ? 'border-[#D5B45C] bg-[#0F3F33]/10 dark:bg-[#1B4C3B]'
                              : 'border-[#0F3F33]/10 dark:border-[#D5B45C]/15 bg-[#FFFFFF] dark:bg-[#0F2F24] hover:border-[#D5B45C]/55'
                          }`}
                        >
                          <div>
                            <div className="text-[12px] font-bold">{city.nameAr}</div>
                            <div className="text-[10px] text-[#56635E] dark:text-[#A5B8B0]">
                              {city.countryAr} · {PRAYER_CALC_METHODS[city.method].labelAr}
                            </div>
                          </div>
                          {active && (
                            <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[#D5B45C] text-[#0B2019]">
                              مختارة
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
};
