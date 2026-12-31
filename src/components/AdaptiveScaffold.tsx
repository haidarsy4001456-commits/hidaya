import React from 'react';
import {
  BarChart3,
  Bell,
  BookOpen,
  Bookmark,
  Compass,
  Home,
  Layers,
  Menu,
  Moon,
  Settings,
  Sun,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import type { NavRoute } from '../types/hidaya';
import { useApp } from '../context/AppContext';
import { HidayaLogo } from './HidayaLogo';
import { HIDAYA_ICON_URL } from '../data/seedAthkar';
import { OfflineIndicator } from './OfflineIndicator';
import { PWAInstallButton } from './PWAInstallButton';
import { formatDigits } from '../services/numerals';

interface NavItemDef {
  id: NavRoute;
  label: string;
  icon: React.FC<{ className?: string }>;
}

// Mobile bottom bar: 5 balanced tabs without Quran Daily Wird
const MOBILE_NAV_ITEMS: Array<{
  id: 'home' | 'athkar' | 'counter' | 'qibla' | 'settings';
  label: string;
  icon: React.FC<{ className?: string }>;
}> = [
  { id: 'home', label: 'الرئيسية', icon: Home },
  { id: 'athkar', label: 'الأذكار', icon: Moon },
  { id: 'counter', label: 'المسبحة', icon: BeadedRingNavIcon },
  { id: 'qibla', label: 'القبلة', icon: Compass },
  { id: 'settings', label: 'الإعدادات', icon: Settings },
];

// Desktop rail keeps all routes including the 5-mode counter studio directly reachable
const DESKTOP_NAV_ITEMS: NavItemDef[] = [
  { id: 'home', label: 'العداد الرئيسي', icon: BeadedRingNavIcon },
  { id: 'counter', label: 'أنماط العداد', icon: Layers },
  { id: 'athkar', label: 'الأذكار', icon: BookOpen },
  { id: 'reminders', label: 'التنبيهات', icon: Bell },
  { id: 'stats', label: 'الإحصائيات', icon: BarChart3 },
];

function BeadedRingNavIcon({ className = 'w-5 h-5' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.9"
      className={className}
      aria-hidden="true"
    >
      <circle cx="12" cy="4" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="17.6" cy="6.4" r="1.35" fill="currentColor" stroke="none" />
      <circle cx="20" cy="12" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="17.6" cy="17.6" r="1.35" fill="currentColor" stroke="none" />
      <circle cx="12" cy="20" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="6.4" cy="17.6" r="1.35" fill="currentColor" stroke="none" />
      <circle cx="4" cy="12" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="6.4" cy="6.4" r="1.35" fill="currentColor" stroke="none" />
    </svg>
  );
}

export const AdaptiveScaffold: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const {
    activeRoute,
    setActiveRoute,
    preferences,
    updatePreferences,
    toggleTheme,
    menuOpen,
    setMenuOpen,
    openPrayerModal,
    prayerModalOpen,
    prayerModalTab,
    todayTotalCount,
    salawatPromptOpen,
    acknowledgeSalawat,
    snoozeSalawat15m,
    dismissSalawatPrompt,
    toast,
    dismissToast,
  } = useApp();

  const isDark = preferences.themeMode === 'dark_emerald';

  return (
    <div className="min-h-screen bg-[#F7F6F0] text-[#1A2B25] dark:bg-[#0A1F18] dark:text-[#F5F1E6] transition-colors duration-200 flex">
      <OfflineIndicator />
      {/* Tablet / Desktop RTL Right-Side NavigationRail */}
      <aside className="hidden md:flex md:flex-col md:w-20 lg:w-60 shrink-0 sticky top-0 h-screen border-l border-[#0F3F33]/14 dark:border-[#D4AF37]/24 bg-[#FFFFFF] dark:bg-[#0A1F18] z-30">
        <div className="px-4 lg:px-5 pt-6 pb-5 flex items-center justify-center lg:justify-start border-b border-[#0F3F33]/10 dark:border-[#D4AF37]/16">
          <div className="lg:hidden">
            <HidayaLogo size={42} showText={false} />
          </div>
          <div className="hidden lg:block">
            <HidayaLogo size={42} showText />
          </div>
        </div>

        <nav
          aria-label="التنقل الرئيسي"
          className="flex-1 py-5 px-2.5 lg:px-3.5 space-y-1.5"
        >
          {DESKTOP_NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const active = activeRoute === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveRoute(item.id)}
                className={`w-full min-h-[46px] flex flex-col lg:flex-row items-center justify-center lg:justify-start gap-1 lg:gap-3 px-2 lg:px-4 rounded-xl transition-colors duration-150 cursor-pointer border ${
                  active
                    ? 'bg-[#0F3F33] text-[#F7F5EF] border-[#D4AF37]/55 dark:bg-[#D4AF37]/16 dark:text-[#EED078] dark:border-[#D4AF37]/55 font-semibold'
                    : 'border-transparent text-[#4C5C57] dark:text-[#A5B8B0] hover:bg-[#ECE6D6] dark:hover:bg-[#143A2E]'
                }`}
              >
                <Icon className="w-5 h-5 shrink-0" />
                <span className="text-xs lg:text-[14px] leading-none whitespace-nowrap">
                  {item.label}
                </span>
              </button>
            );
          })}
        </nav>

        <div className="p-3 lg:p-4 border-t border-[#0F3F33]/10 dark:border-[#D4AF37]/16 space-y-2">
          <div className="hidden lg:flex items-center justify-between px-2 py-1 text-xs text-[#56635E] dark:text-[#A5B8B0]">
            <span>إجمالي اليوم</span>
            <span dir="ltr" className="font-mono-tabular font-bold text-[#0F3F33] dark:text-[#E8C87A]">
              {formatDigits(todayTotalCount, preferences.numeralStyle ?? 'western')}
            </span>
          </div>

          <button
            type="button"
            onClick={toggleTheme}
            aria-label={isDark ? 'النمط العاجي الفاتح' : 'النمط الزمردي الداكن'}
            className="w-full min-h-[44px] flex items-center justify-center lg:justify-start gap-2.5 px-3 rounded-xl border border-[#0F3F33]/12 dark:border-[#D4AF37]/22 text-[#0F3F33] dark:text-[#F6F1E4] hover:bg-[#ECE6D6] dark:hover:bg-[#143A2E] transition-colors cursor-pointer"
          >
            {isDark ? (
              <Sun className="w-4 h-4 text-[#E0BF73] shrink-0" />
            ) : (
              <Moon className="w-4 h-4 text-[#0F3F33] shrink-0" />
            )}
            <span className="hidden lg:inline text-sm">
              {isDark ? 'النمط العاجي' : 'النمط الزمردي'}
            </span>
          </button>

          <button
            type="button"
            onClick={() => setActiveRoute('settings')}
            className={`w-full min-h-[44px] flex items-center justify-center lg:justify-start gap-2.5 px-3 rounded-xl border transition-colors cursor-pointer ${
              activeRoute === 'settings'
                ? 'bg-[#0F3F33] text-[#F7F5EF] border-[#D4AF37]/55 dark:bg-[#D4AF37]/16 dark:text-[#EED078] dark:border-[#D4AF37]/55 font-semibold'
                : 'border-[#0F3F33]/12 dark:border-[#D4AF37]/22 text-[#0F3F33] dark:text-[#F6F1E4] hover:bg-[#ECE6D6] dark:hover:bg-[#143A2E]'
            }`}
          >
            <Settings className="w-4 h-4 text-[#9C7934] dark:text-[#E0BF73] shrink-0" />
            <span className="hidden lg:inline text-sm">الإعدادات</span>
          </button>

          <PWAInstallButton variant="compact" />
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 min-w-0 flex flex-col min-h-screen">
        {/* Mobile Top Header (hidden on HomeScreen which renders the minimal approved header) */}
        {activeRoute !== 'home' && (
          <header className="md:hidden sticky top-0 z-30 pt-safe bg-[#F7F6F0] dark:bg-[#0A1F18] border-b border-[#E6DFCE] dark:border-[#DFBE6A]/22">
            <div className="h-14 px-3 flex items-center justify-between gap-2 relative">
              {/* Right side (RTL start): Notifications bell */}
              <button
                type="button"
                onClick={() => setActiveRoute('reminders')}
                aria-label="التنبيهات والتذكيرات"
                className="w-10 h-10 rounded-xl flex items-center justify-center text-[#1A2B25] dark:text-[#DFBE6A] hover:bg-[#ECE7DA] dark:hover:bg-[#122E24] cursor-pointer"
              >
                <Bell className="w-5 h-5" />
              </button>

              {/* Center: Ornate Emblem + Calligraphy Brand */}
              <div className="flex items-center gap-2 select-none">
                <img
                  src={HIDAYA_ICON_URL}
                  alt="شعار هداية"
                  className="w-9 h-9 rounded-lg object-cover border border-[#D4AF37]/60 shadow-sm"
                />
                <span className="font-dhikr text-xl font-semibold leading-none text-[#0F3F33] dark:text-[#EBD08A]">
                  هداية
                </span>
              </div>

              {/* Left side (RTL end): Sound toggle + Menu drawer */}
              <div className="flex items-center gap-0.5">
                <button
                  type="button"
                  onClick={() => updatePreferences({ soundEnabled: !preferences.soundEnabled })}
                  aria-label={preferences.soundEnabled ? 'كتم الصوت' : 'تفعيل الصوت'}
                  className="w-10 h-10 rounded-xl flex items-center justify-center text-[#1A2B25] dark:text-[#DFBE6A] hover:bg-[#ECE7DA] dark:hover:bg-[#122E24] cursor-pointer"
                >
                  {preferences.soundEnabled ? (
                    <Volume2 className="w-[18px] h-[18px]" />
                  ) : (
                    <VolumeX className="w-[18px] h-[18px] opacity-55" />
                  )}
                </button>
                <button
                  type="button"
                  onClick={() => setMenuOpen(true)}
                  aria-label="القائمة الجانبية"
                  className="w-10 h-10 rounded-xl flex items-center justify-center text-[#1A2B25] dark:text-[#DFBE6A] hover:bg-[#ECE7DA] dark:hover:bg-[#122E24] cursor-pointer"
                >
                  <Menu className="w-5 h-5" />
                </button>
              </div>
            </div>
          </header>
        )}

        {/* Scrollable Route Content */}
        <main
          className={`flex-1 w-full pb-24 ${
            activeRoute === 'home'
              ? 'px-0 pt-0'
              : 'max-w-5xl mx-auto px-3.5 pt-3.5 md:px-8 md:py-6'
          }`}
        >
          <AnimatePresence mode="wait">
            <motion.div
              key={activeRoute}
              initial={{ opacity: 0, y: 6 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -4 }}
              transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
            >
              {children}
            </motion.div>
          </AnimatePresence>
        </main>

        {/* Mobile BottomBar Navigation matching approved 5-tab reference */}
        <nav
          aria-label="التنقل السفلي"
          className="md:hidden fixed bottom-0 inset-x-0 z-30 pb-safe bg-[#FFFFFF] dark:bg-[#081A14] border-t border-[#E6DFCE] dark:border-[#DFBE6A]/22 shadow-[0_-6px_20px_-14px_rgba(0,0,0,0.16)]"
        >
          <div className="mx-auto max-w-md grid grid-cols-5 px-1.5 py-1">
            {MOBILE_NAV_ITEMS.map((item) => {
              const Icon = item.icon;
              const active =
                item.id === 'qibla'
                  ? prayerModalOpen && prayerModalTab === 'qibla'
                  : activeRoute === item.id && !(prayerModalOpen && prayerModalTab === 'qibla');
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    if (item.id === 'qibla') {
                      openPrayerModal('qibla');
                    } else {
                      setActiveRoute(item.id);
                    }
                  }}
                  className={`relative flex flex-col items-center justify-center gap-1 min-h-[52px] rounded-xl transition-colors cursor-pointer ${
                    active
                      ? 'text-[#B5913D] dark:text-[#DFBE6A] font-bold'
                      : 'text-[#6A7570] dark:text-[#8EA59C] hover:text-[#1A2B25] dark:hover:text-[#E5D7AE]'
                  }`}
                >
                  {active && (
                    <span
                      aria-hidden="true"
                      className="w-7 h-[2.5px] rounded-full bg-[#B5913D] dark:bg-[#DFBE6A] absolute -top-1"
                    />
                  )}
                  <Icon className="w-[20px] h-[20px]" />
                  <span className="text-[10px] leading-none whitespace-nowrap truncate max-w-full">
                    {item.label}
                  </span>
                </button>
              );
            })}
          </div>
        </nav>
      </div>

      {/* Mobile Side Menu Drawer (opened from left menu button) */}
      <AnimatePresence>
        {menuOpen && (
          <div
            className="md:hidden fixed inset-0 z-50 flex justify-end"
            role="dialog"
            aria-modal="true"
            aria-label="القائمة الجانبية"
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setMenuOpen(false)}
              className="absolute inset-0 bg-[#05120D]/60 backdrop-blur-[2px]"
            />
            <motion.aside
              initial={{ x: '-100%' }}
              animate={{ x: 0 }}
              exit={{ x: '-100%' }}
              transition={{ type: 'spring', stiffness: 360, damping: 34 }}
              className="relative w-72 max-w-[82vw] h-full bg-[#F7F6F0] dark:bg-[#0B221A] border-r border-[#E6DFCE] dark:border-[#DFBE6A]/25 shadow-2xl flex flex-col pt-safe pb-safe"
            >
              <div className="px-4 py-4 border-b border-[#E6DFCE] dark:border-[#DFBE6A]/20 flex items-center justify-between">
                <HidayaLogo size={36} showText />
                <button
                  type="button"
                  onClick={() => setMenuOpen(false)}
                  aria-label="إغلاق القائمة"
                  className="w-9 h-9 rounded-xl flex items-center justify-center text-[#1A2B25] dark:text-[#DFBE6A] hover:bg-[#ECE7DA] dark:hover:bg-[#122E24] cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <div className="flex-1 overflow-y-auto px-3 py-3 space-y-1.5">
                {[
                  {
                    label: 'الرئيسية',
                    icon: Home,
                    active: activeRoute === 'home',
                    onClick: () => setActiveRoute('home'),
                  },
                  {
                    label: 'المسبحة الرقمية',
                    icon: BeadedRingNavIcon,
                    active: activeRoute === 'counter',
                    onClick: () => setActiveRoute('counter'),
                  },
                  {
                    label: 'الأذكار وحصن المسلم',
                    icon: Bookmark,
                    active: activeRoute === 'athkar',
                    onClick: () => setActiveRoute('athkar'),
                  },
                  {
                    label: 'مواقيت الصلاة والقبلة',
                    icon: Compass,
                    active: prayerModalOpen,
                    onClick: () => openPrayerModal('qibla'),
                  },
                  {
                    label: 'التنبيهات والصلاة على النبي ﷺ',
                    icon: Bell,
                    active: activeRoute === 'reminders',
                    onClick: () => setActiveRoute('reminders'),
                  },
                  {
                    label: 'الإحصائيات اليومية',
                    icon: BarChart3,
                    active: activeRoute === 'stats',
                    onClick: () => setActiveRoute('stats'),
                  },
                  {
                    label: 'الإعدادات',
                    icon: Settings,
                    active: activeRoute === 'settings',
                    onClick: () => setActiveRoute('settings'),
                  },
                ].map((entry) => {
                  const Icon = entry.icon;
                  return (
                    <button
                      key={entry.label}
                      type="button"
                      onClick={() => {
                        setMenuOpen(false);
                        entry.onClick();
                      }}
                      className={`w-full min-h-[44px] px-3 rounded-xl flex items-center gap-3 text-[13px] transition-colors cursor-pointer border ${
                        entry.active
                          ? 'bg-[#B5913D]/12 dark:bg-[#DFBE6A]/15 border-[#C4A04B]/45 dark:border-[#DFBE6A]/45 text-[#1A2B25] dark:text-[#F5F1E6] font-bold'
                          : 'border-transparent text-[#4A5953] dark:text-[#BDD0C8] hover:bg-[#EDE9DC] dark:hover:bg-[#122E24]'
                      }`}
                    >
                      <Icon className="w-[18px] h-[18px] text-[#B5913D] dark:text-[#DFBE6A] shrink-0" />
                      <span className="truncate">{entry.label}</span>
                    </button>
                  );
                })}
              </div>

              <div className="p-3 border-t border-[#E6DFCE] dark:border-[#DFBE6A]/20 space-y-2">
                <button
                  type="button"
                  onClick={toggleTheme}
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[#E6DFCE] dark:border-[#DFBE6A]/25 bg-[#FFFFFF] dark:bg-[#122E24] flex items-center justify-between text-[12.5px] font-semibold text-[#1A2B25] dark:text-[#F5F1E6] cursor-pointer"
                >
                  <span className="flex items-center gap-2.5">
                    {isDark ? (
                      <Sun className="w-4 h-4 text-[#DFBE6A]" />
                    ) : (
                      <Moon className="w-4 h-4 text-[#B5913D]" />
                    )}
                    {isDark ? 'الوضع النهاري' : 'الوضع الليلي'}
                  </span>
                  <span className="text-[11px] text-[#64706A] dark:text-[#9EB5AC]">
                    تبديل
                  </span>
                </button>
                <div className="px-2 flex items-center justify-between text-[11px] text-[#64706A] dark:text-[#9EB5AC]">
                  <span>إجمالي أذكار اليوم</span>
                  <span dir="ltr" className="font-mono-tabular font-bold text-[#B5913D] dark:text-[#DFBE6A]">
                    {formatDigits(todayTotalCount, preferences.numeralStyle ?? 'western')}
                  </span>
                </div>
              </div>
            </motion.aside>
          </div>
        )}
      </AnimatePresence>

      {/* Interactive Salawat Notification Card */}
      <AnimatePresence>
        {salawatPromptOpen && (
          <motion.div
            initial={{ opacity: 0, y: -18 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -14 }}
            transition={{ duration: 0.18 }}
            role="alertdialog"
            aria-label="تذكير الصلاة على النبي ﷺ"
            className="fixed top-4 inset-x-3 md:inset-x-auto md:left-6 md:w-96 z-50"
          >
            <div className="dhikr-ornate-card rounded-2xl bg-[#0A221B] text-[#FBF5E4] p-4 space-y-3 shadow-xl">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="text-xs font-bold text-[#E0BF73]">
                    تذكير الصلاة على النبي ﷺ
                  </div>
                  <p className="font-dhikr text-lg font-bold mt-0.5 leading-snug">
                    اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ
                  </p>
                </div>
                <button
                  type="button"
                  onClick={dismissSalawatPrompt}
                  aria-label="إغلاق"
                  className="p-1 text-[#A5B8B0] hover:text-white cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <div className="grid grid-cols-3 gap-2">
                <button
                  type="button"
                  onClick={acknowledgeSalawat}
                  className="gold-listen-btn min-h-[38px] rounded-xl text-[11px] font-extrabold cursor-pointer px-1"
                >
                  صليت عليه ﷺ
                </button>
                <button
                  type="button"
                  onClick={snoozeSalawat15m}
                  className="min-h-[38px] rounded-xl border border-[#D4AF37]/40 text-[11px] font-bold text-[#F1DC9E] cursor-pointer px-1"
                >
                  تأجيل 15 د
                </button>
                <button
                  type="button"
                  onClick={() => {
                    dismissSalawatPrompt();
                    setActiveRoute('home');
                  }}
                  className="min-h-[38px] rounded-xl border border-[#D4AF37]/25 text-[11px] font-semibold text-[#D6E3DC] cursor-pointer px-1"
                >
                  فتح هداية
                </button>
              </div>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Transient Toast Banner */}
      <AnimatePresence>
        {toast && (
          <motion.div
            key={toast.id}
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 10 }}
            transition={{ duration: 0.18 }}
            role="status"
            aria-live="polite"
            className="fixed bottom-20 md:bottom-6 inset-x-4 md:inset-x-auto md:left-6 md:max-w-sm z-50"
          >
            <div
              className={`flex items-center justify-between gap-3 px-4 py-3 rounded-xl border text-sm font-medium shadow-md ${
                toast.tone === 'success'
                  ? 'bg-[#0F3F33] text-[#F7F5EF] border-[#D4AF37]/60 dark:bg-[#12392E] dark:border-[#D4AF37]/60'
                  : toast.tone === 'warning'
                  ? 'bg-[#6F4312] text-[#FFF7E8] border-[#D4AF37]/60'
                  : 'bg-[#FFFFFF] text-[#1C2623] border-[#0F3F33]/20 dark:bg-[#0E2C23] dark:text-[#F6F1E4] dark:border-[#D4AF37]/40'
              }`}
            >
              <span>{toast.message}</span>
              <button
                type="button"
                onClick={dismissToast}
                aria-label="إغلاق التنبيه"
                className="p-1 opacity-75 hover:opacity-100 cursor-pointer shrink-0"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};
