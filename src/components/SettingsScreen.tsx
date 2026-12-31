import React, { useRef, useState } from 'react';
import {
  BarChart3,
  Bell,
  ChevronDown,
  ChevronLeft,
  ChevronUp,
  Database,
  Download,
  Info,
  Keyboard,
  Moon,
  Palette,
  SlidersHorizontal,
  Sun,
  Upload,
  Vibrate,
  Volume2,
  VolumeX,
} from 'lucide-react';
import type {
  BackupValidationResult,
  BeadMaterial,
  RingFinish,
} from '../types/hidaya';
import { useApp } from '../context/AppContext';
import { DEFAULT_PREFERENCES } from '../data/seedAthkar';
import { BEAD_MATERIAL_META } from '../services/statsEngine';
import { formatDigits } from '../services/numerals';
import { PWAInstallButton } from './PWAInstallButton';

const MATERIALS: BeadMaterial[] = ['pearl', 'amber', 'emerald', 'aqeeq', 'obsidian', 'wood'];

export const SettingsScreen: React.FC = () => {
  const {
    preferences,
    reminders,
    setActiveRoute,
    setThemeMode,
    setBeadMaterial,
    updatePreferences,
    updatePrayerSettings,
    updateReminder,
    exportBackupJson,
    validateBackup,
    applyBackup,
    showToast,
  } = useApp();

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [validationResult, setValidationResult] = useState<BackupValidationResult | null>(null);
  const [extraExpanded, setExtraExpanded] = useState(false);

  const isDark = preferences.themeMode === 'dark_emerald';
  const numeralStyle = preferences.numeralStyle ?? 'western';
  const prayerSettings = preferences.prayerSettings ?? DEFAULT_PREFERENCES.prayerSettings!;

  const morningReminder = reminders.find(
    (r) => r.id === 'rem-morning' || r.title.includes('أذكار الصباح')
  );
  const eveningReminder = reminders.find(
    (r) => r.id === 'rem-evening' || r.title.includes('أذكار المساء')
  );
  const athkarAlertsEnabled = Boolean(
    (morningReminder?.enabled ?? false) || (eveningReminder?.enabled ?? false)
  );

  const handleToggleAthkarAlerts = (enabled: boolean) => {
    let matched = false;
    if (morningReminder) {
      updateReminder(morningReminder.id, { enabled });
      matched = true;
    }
    if (eveningReminder) {
      updateReminder(eveningReminder.id, { enabled });
      matched = true;
    }
    if (!matched) {
      showToast('يمكنك إضافة تذكيرات الأذكار من شاشة التنبيهات.', 'info');
    } else {
      showToast(
        enabled
          ? 'تم تفعيل تنبيهات أذكار الصباح والمساء.'
          : 'تم إيقاف تنبيهات أذكار الصباح والمساء.',
        'info'
      );
    }
  };

  const fridaySalawatEnabled = preferences.fridaySalawatEnabled ?? true;

  const handleToggleFridaySalawat = (enabled: boolean) => {
    updatePreferences({ fridaySalawatEnabled: enabled });
    if (
      enabled &&
      typeof window !== 'undefined' &&
      'Notification' in window &&
      Notification.permission === 'default'
    ) {
      void Notification.requestPermission();
    }
    showToast(
      enabled
        ? 'تم تفعيل تذكير الصلاة على النبي يوم الجمعة.'
        : 'تم إيقاف تذكير الصلاة على النبي يوم الجمعة.',
      'info'
    );
  };

  const handleImportFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const raw = typeof reader.result === 'string' ? reader.result : '';
      const result = validateBackup(raw);
      setValidationResult(result);
      if (!result.valid) {
        showToast(result.errors[0] || 'ملف النسخة الاحتياطية غير صالح.', 'warning');
      }
    };
    reader.readAsText(file, 'utf-8');
  };

  const handleApplyBackup = async (strategy: 'merge' | 'replace') => {
    if (!validationResult?.payload) return;
    await applyBackup(validationResult.payload, strategy);
    setValidationResult(null);
  };

  const cardClass = isDark
    ? 'bg-gradient-to-b from-[#122E24] to-[#0D251C] border-[#DFBE6A]/22'
    : 'bg-[#FFFFFF] border-[#E6DFCE]';
  const dividerClass = isDark ? 'divide-[#DFBE6A]/14' : 'divide-[#E6DFCE]';
  const headingColor = isDark ? 'text-[#DFBE6A]' : 'text-[#9C7934]';
  const titleColor = isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]';
  const mutedColor = isDark ? 'text-[#9EB5AC]' : 'text-[#5A6762]';

  return (
    <div dir="rtl" className="max-w-lg md:max-w-2xl mx-auto space-y-4 pb-4">
      {/* Page Title */}
      <div className="px-0.5 pt-1">
        <h1 className={`text-[22px] font-bold leading-snug ${titleColor}`}>
          الإعدادات
        </h1>
        <p className={`text-[12.5px] mt-0.5 ${mutedColor}`}>
          تخصيص المظهر والتنبيهات والنسخ الاحتياطي
        </p>
      </div>

      {/* 1. Appearance & Display */}
      <section className={`rounded-2xl border p-4 space-y-3.5 ${cardClass}`}>
        <div className="flex items-center gap-2">
          <Palette className={`w-[18px] h-[18px] ${headingColor}`} strokeWidth={1.8} />
          <h2 className={`text-[14.5px] font-bold ${titleColor}`}>المظهر والعرض</h2>
        </div>

        <div className="space-y-2">
          <div className={`text-[12px] font-semibold ${mutedColor}`}>نمط الألوان</div>
          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={() => setThemeMode('ivory_light')}
              className={`min-h-[46px] px-3 rounded-xl border flex items-center justify-center gap-2 text-[13px] font-semibold transition-colors cursor-pointer ${
                !isDark
                  ? 'bg-[#1A2B25] text-[#F7F6F0] border-[#1A2B25]'
                  : 'bg-[#0A1F18] text-[#DCE8E3] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/50'
              }`}
            >
              <Sun className="w-4 h-4 shrink-0" />
              الوضع النهاري
            </button>
            <button
              type="button"
              onClick={() => setThemeMode('dark_emerald')}
              className={`min-h-[46px] px-3 rounded-xl border flex items-center justify-center gap-2 text-[13px] font-semibold transition-colors cursor-pointer ${
                isDark
                  ? 'bg-[#DFBE6A] text-[#0A1F18] border-[#DFBE6A]'
                  : 'bg-[#F7F6F0] text-[#31433D] border-[#E6DFCE] hover:border-[#C4A04B]/60'
              }`}
            >
              <Moon className="w-4 h-4 shrink-0" />
              الوضع الليلي
            </button>
          </div>
        </div>

        <div className="space-y-2 pt-1">
          <div className={`text-[12px] font-semibold ${mutedColor}`}>صيغة الأرقام</div>
          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={() => updatePreferences({ numeralStyle: 'hindi' })}
              className={`min-h-[44px] px-3 rounded-xl border text-[12.5px] font-semibold transition-colors cursor-pointer ${
                numeralStyle === 'hindi'
                  ? isDark
                    ? 'bg-[#DFBE6A] text-[#0A1F18] border-[#DFBE6A]'
                    : 'bg-[#1A2B25] text-[#F7F6F0] border-[#1A2B25]'
                  : isDark
                  ? 'bg-[#0A1F18] text-[#DCE8E3] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/50'
                  : 'bg-[#F7F6F0] text-[#31433D] border-[#E6DFCE] hover:border-[#C4A04B]/60'
              }`}
            >
              الأرقام العربية (<span dir="ltr">١٢٣</span>)
            </button>
            <button
              type="button"
              onClick={() => updatePreferences({ numeralStyle: 'western' })}
              className={`min-h-[44px] px-3 rounded-xl border text-[12.5px] font-semibold transition-colors cursor-pointer ${
                numeralStyle === 'western'
                  ? isDark
                    ? 'bg-[#DFBE6A] text-[#0A1F18] border-[#DFBE6A]'
                    : 'bg-[#1A2B25] text-[#F7F6F0] border-[#1A2B25]'
                  : isDark
                  ? 'bg-[#0A1F18] text-[#DCE8E3] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/50'
                  : 'bg-[#F7F6F0] text-[#31433D] border-[#E6DFCE] hover:border-[#C4A04B]/60'
              }`}
            >
              الأرقام الإنجليزية (<span dir="ltr">123</span>)
            </button>
          </div>
        </div>
      </section>

      {/* 2. Notifications & Alerts */}
      <section className={`rounded-2xl border overflow-hidden ${cardClass}`}>
        <div
          className={`px-4 pt-4 pb-3 flex items-center gap-2 border-b ${
            isDark ? 'border-[#DFBE6A]/14' : 'border-[#E6DFCE]'
          }`}
        >
          <Bell className={`w-[18px] h-[18px] ${headingColor}`} strokeWidth={1.8} />
          <h2 className={`text-[14.5px] font-bold ${titleColor}`}>الإشعارات والتنبيهات</h2>
        </div>

        <div className={`divide-y ${dividerClass}`}>
          <SettingSwitchRow
            isDark={isDark}
            title="تنبيهات الأذان ومواقيت الصلاة"
            description="تفعيل أو إيقاف إشعارات الصلوات الخمس"
            checked={Boolean(prayerSettings.alertsEnabled)}
            onChange={(alertsEnabled) => updatePrayerSettings({ alertsEnabled })}
          />
          <SettingSwitchRow
            isDark={isDark}
            title="تذكير أذكار الصباح والمساء"
            description="إشعارات الأذكار اليومية بعد الفجر والعصر"
            checked={athkarAlertsEnabled}
            onChange={handleToggleAthkarAlerts}
          />
          <SettingSwitchRow
            isDark={isDark}
            title="تذكير الصلاة على النبي يوم الجمعة"
            description="إشعار أسبوعي عند دخول يوم الجمعة"
            checked={fridaySalawatEnabled}
            onChange={handleToggleFridaySalawat}
          />
          <button
            type="button"
            onClick={() => setActiveRoute('reminders')}
            className="w-full px-4 py-3 flex items-center justify-between gap-2 text-right transition-colors cursor-pointer hover:opacity-85"
          >
            <span className={`text-[12.5px] font-semibold ${headingColor}`}>
              تخصيص أوقات السكينة والصلاة على النبي ﷺ
            </span>
            <ChevronLeft className={`w-4 h-4 shrink-0 ${mutedColor}`} />
          </button>
        </div>
      </section>

      {/* 3. Data & JSON Backup (Existing logic untouched) */}
      <section className={`rounded-2xl border p-4 space-y-3 ${cardClass}`}>
        <div className="flex items-center gap-2">
          <Database className={`w-[18px] h-[18px] ${headingColor}`} strokeWidth={1.8} />
          <h2 className={`text-[14.5px] font-bold ${titleColor}`}>
            البيانات والنسخ الاحتياطي
          </h2>
        </div>

        <p className={`text-[12px] leading-relaxed ${mutedColor}`}>
          صدّر بياناتك أو استورد نسخة احتياطية بصيغة JSON محلياً على جهازك.
        </p>

        <input
          ref={fileInputRef}
          type="file"
          accept=".json,application/json"
          className="hidden"
          onChange={handleImportFile}
        />

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={exportBackupJson}
            className={`min-h-[46px] px-3 rounded-xl border flex items-center justify-center gap-2 text-[12.5px] font-bold transition-colors cursor-pointer ${
              isDark
                ? 'bg-[#DFBE6A] text-[#0A1F18] border-[#DFBE6A] hover:bg-[#EED078]'
                : 'bg-[#1A2B25] text-[#F7F6F0] border-[#1A2B25] hover:bg-[#243B33]'
            }`}
          >
            <Download className="w-4 h-4 shrink-0" />
            تصدير JSON
          </button>
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className={`min-h-[46px] px-3 rounded-xl border flex items-center justify-center gap-2 text-[12.5px] font-semibold transition-colors cursor-pointer ${
              isDark
                ? 'bg-[#0A1F18] text-[#EED078] border-[#DFBE6A]/35 hover:border-[#DFBE6A]/60'
                : 'bg-[#F7F6F0] text-[#1A2B25] border-[#C4A04B]/60 hover:border-[#C4A04B]'
            }`}
          >
            <Upload className="w-4 h-4 shrink-0" />
            استيراد JSON
          </button>
        </div>

        {validationResult && (
          <div
            className={`rounded-xl border p-3 space-y-2.5 text-[12px] ${
              validationResult.valid
                ? isDark
                  ? 'bg-[#0A1F18] border-[#DFBE6A]/40 text-[#DCE8E3]'
                  : 'bg-[#FCF9F0] border-[#C4A04B]/55 text-[#1A2B25]'
                : isDark
                ? 'bg-[#2C1414] border-[#B42318]/60 text-[#F5B7B1]'
                : 'bg-[#FEF3F2] border-[#F04438]/40 text-[#B42318]'
            }`}
          >
            {validationResult.valid && validationResult.summary ? (
              <>
                <div className="font-bold">
                  الملف جاهز للاستعادة ({formatDigits(validationResult.summary.athkarCount, numeralStyle)} ذكر ·{' '}
                  {formatDigits(validationResult.summary.totalTasbihCount, numeralStyle)} تسبيحة ·{' '}
                  {formatDigits(validationResult.summary.remindersCount, numeralStyle)} تذكير)
                </div>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => void handleApplyBackup('merge')}
                    className={`min-h-[38px] rounded-lg border font-bold cursor-pointer ${
                      isDark
                        ? 'bg-[#DFBE6A] text-[#0A1F18] border-[#DFBE6A]'
                        : 'bg-[#1A2B25] text-[#F7F6F0] border-[#1A2B25]'
                    }`}
                  >
                    دمج البيانات
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleApplyBackup('replace')}
                    className={`min-h-[38px] rounded-lg border font-semibold cursor-pointer ${
                      isDark
                        ? 'border-[#DFBE6A]/35 text-[#EED078]'
                        : 'border-[#C4A04B]/60 text-[#9C7934]'
                    }`}
                  >
                    استبدال الكل
                  </button>
                </div>
              </>
            ) : (
              <div>{validationResult.errors[0] || 'تعذرت قراءة الملف.'}</div>
            )}
          </div>
        )}
      </section>

      {/* Collapsible Extra Preferences (Preserves existing counter/goals/tactile settings) */}
      <section className={`rounded-2xl border overflow-hidden ${cardClass}`}>
        <button
          type="button"
          onClick={() => setExtraExpanded((v) => !v)}
          className="w-full px-4 py-3.5 flex items-center justify-between gap-2 text-right cursor-pointer"
        >
          <span className="flex items-center gap-2">
            <SlidersHorizontal className={`w-[17px] h-[17px] ${headingColor}`} strokeWidth={1.8} />
            <span className={`text-[13.5px] font-bold ${titleColor}`}>
              تخصيص إضافي للمسبحة والأهداف
            </span>
          </span>
          {extraExpanded ? (
            <ChevronUp className={`w-4 h-4 ${mutedColor}`} />
          ) : (
            <ChevronDown className={`w-4 h-4 ${mutedColor}`} />
          )}
        </button>

        {extraExpanded && (
          <div
            className={`px-4 pb-4 pt-3 space-y-4 border-t ${
              isDark ? 'border-[#DFBE6A]/14' : 'border-[#E6DFCE]'
            }`}
          >
            {/* Daily Goals */}
            <div className="grid grid-cols-2 gap-2.5">
              <label className="space-y-1 text-[11.5px]">
                <span className={`font-semibold ${mutedColor}`}>هدف الذكر اليومي</span>
                <input
                  type="number"
                  min={10}
                  max={10000}
                  dir="ltr"
                  value={preferences.dailyDhikrGoal}
                  onChange={(e) => {
                    const val = Math.max(10, Math.min(10000, Number(e.target.value) || 10));
                    updatePreferences({ dailyDhikrGoal: val });
                  }}
                  className={`w-full min-h-[40px] rounded-xl border px-3 font-mono-tabular text-sm focus:outline-none ${
                    isDark
                      ? 'bg-[#0A1F18] border-[#DFBE6A]/22 text-[#F5F1E6] focus:border-[#DFBE6A]'
                      : 'bg-[#F7F6F0] border-[#E6DFCE] text-[#1A2B25] focus:border-[#C4A04B]'
                  }`}
                />
              </label>
              <label className="space-y-1 text-[11.5px]">
                <span className={`font-semibold ${mutedColor}`}>هدف الصلاة ﷺ</span>
                <input
                  type="number"
                  min={10}
                  max={10000}
                  dir="ltr"
                  value={preferences.dailySalawatGoal}
                  onChange={(e) => {
                    const val = Math.max(10, Math.min(10000, Number(e.target.value) || 10));
                    updatePreferences({ dailySalawatGoal: val });
                  }}
                  className={`w-full min-h-[40px] rounded-xl border px-3 font-mono-tabular text-sm focus:outline-none ${
                    isDark
                      ? 'bg-[#0A1F18] border-[#DFBE6A]/22 text-[#F5F1E6] focus:border-[#DFBE6A]'
                      : 'bg-[#F7F6F0] border-[#E6DFCE] text-[#1A2B25] focus:border-[#C4A04B]'
                  }`}
                />
              </label>
            </div>

            {/* Ring Finish */}
            <div className="space-y-2">
              <div className={`text-[11.5px] font-semibold ${mutedColor}`}>طلاء خاتم التسبيح</div>
              <div className="grid grid-cols-3 gap-2">
                {(
                  [
                    { id: 'emerald', label: 'زمردي', swatch: '#164536' },
                    { id: 'obsidian', label: 'سبج فاخر', swatch: '#262C30' },
                    { id: 'ivory', label: 'عاجي ملكي', swatch: '#E5DCC6' },
                  ] as { id: RingFinish; label: string; swatch: string }[]
                ).map((item) => {
                  const active = preferences.ringFinish === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => updatePreferences({ ringFinish: item.id })}
                      className={`min-h-[40px] px-2 rounded-xl border flex items-center justify-center gap-1.5 text-[11.5px] font-semibold cursor-pointer ${
                        active
                          ? isDark
                            ? 'bg-[#DFBE6A]/18 border-[#DFBE6A] text-[#EED078]'
                            : 'bg-[#1A2B25] border-[#1A2B25] text-[#F7F6F0]'
                          : isDark
                          ? 'bg-[#0A1F18] border-[#DFBE6A]/20 text-[#DCE8E3]'
                          : 'bg-[#F7F6F0] border-[#E6DFCE] text-[#31433D]'
                      }`}
                    >
                      <span
                        className="w-3 h-3 rounded-full border border-black/20 shrink-0"
                        style={{ backgroundColor: item.swatch }}
                      />
                      {item.label}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Bead Material */}
            <div className="space-y-2">
              <div className={`text-[11.5px] font-semibold ${mutedColor}`}>خامة خرز السبحة</div>
              <div className="grid grid-cols-3 sm:grid-cols-6 gap-2">
                {MATERIALS.map((mat) => {
                  const meta = BEAD_MATERIAL_META[mat];
                  const selected = preferences.beadMaterial === mat;
                  return (
                    <button
                      key={mat}
                      type="button"
                      onClick={() => setBeadMaterial(mat)}
                      className={`min-h-[54px] flex flex-col items-center justify-center gap-1 rounded-xl border cursor-pointer ${
                        selected
                          ? isDark
                            ? 'border-[#DFBE6A] bg-[#183A31]'
                            : 'border-[#C4A04B] bg-[#FCF9F0]'
                          : isDark
                          ? 'border-[#DFBE6A]/16 bg-[#0A1F18]'
                          : 'border-[#E6DFCE] bg-[#F7F6F0]'
                      }`}
                    >
                      <span
                        className="w-5 h-5 rounded-full border border-black/15"
                        style={{
                          background: `radial-gradient(circle at 30% 30%, ${meta.gradientFrom}, ${meta.gradientVia}, ${meta.gradientTo})`,
                        }}
                      />
                      <span className={`text-[10.5px] font-medium ${titleColor}`}>
                        {meta.label}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Tactile & Sound toggles */}
            <div
              className={`rounded-xl border divide-y ${
                isDark
                  ? 'border-[#DFBE6A]/16 divide-[#DFBE6A]/12 bg-[#0A1F18]'
                  : 'border-[#E6DFCE] divide-[#E6DFCE] bg-[#F7F6F0]'
              }`}
            >
              <SettingSwitchRow
                isDark={isDark}
                icon={
                  preferences.soundEnabled ? (
                    <Volume2 className="w-4 h-4" />
                  ) : (
                    <VolumeX className="w-4 h-4" />
                  )
                }
                title="صوت النقر ونغمة الدورة"
                checked={preferences.soundEnabled}
                onChange={(soundEnabled) => updatePreferences({ soundEnabled })}
              />
              <SettingSwitchRow
                isDark={isDark}
                icon={<Vibrate className="w-4 h-4" />}
                title="الاهتزاز اللمسي"
                checked={preferences.hapticEnabled}
                onChange={(hapticEnabled) => updatePreferences({ hapticEnabled })}
              />
              <SettingSwitchRow
                isDark={isDark}
                icon={<Vibrate className="w-4 h-4" />}
                title="الانتقال التلقائي في الأذكار"
                checked={preferences.autoAdvanceWird}
                onChange={(autoAdvanceWird) => updatePreferences({ autoAdvanceWird })}
              />
              <SettingSwitchRow
                isDark={isDark}
                icon={<Keyboard className="w-4 h-4" />}
                title="أزرار الصوت للعد"
                checked={preferences.volumeKeysEnabled}
                onChange={(volumeKeysEnabled) => updatePreferences({ volumeKeysEnabled })}
              />
            </div>

            <div className="flex items-center justify-between gap-2">
              <button
                type="button"
                onClick={() => setActiveRoute('stats')}
                className={`min-h-[42px] px-4 rounded-xl border flex items-center gap-2 text-[12px] font-semibold cursor-pointer ${
                  isDark
                    ? 'bg-[#0A1F18] border-[#DFBE6A]/28 text-[#EED078]'
                    : 'bg-[#FCF9F0] border-[#C4A04B]/55 text-[#1A2B25]'
                }`}
              >
                <BarChart3 className="w-4 h-4" />
                الإحصائيات اليومية
              </button>
              <PWAInstallButton variant="compact" />
            </div>
          </div>
        )}
      </section>

      {/* 4. About App Card — Exact requested text only */}
      <section className={`rounded-2xl border p-4 space-y-2.5 ${cardClass}`}>
        <div className="flex items-center gap-2">
          <Info className={`w-[18px] h-[18px] ${headingColor}`} strokeWidth={1.8} />
          <h2 className={`text-[14.5px] font-bold ${titleColor}`}>حول التطبيق</h2>
        </div>

        <div className={`text-[13px] leading-[1.9] space-y-1 ${mutedColor}`}>
          <p className={`font-bold ${titleColor}`}>هداية - أذكار ومواقيت الصلاة</p>
          <p>تطبيق مجاني للمسلمين، يعمل أوفلاين وأونلاين.</p>
          <p>
            جميع الحقوق محفوظة؛ يُمنع منعاً باتاً نسخ التطبيق أو تعديله أو إعادة نشره دون إذن.
          </p>
        </div>
      </section>
    </div>
  );
};

interface SettingSwitchRowProps {
  isDark: boolean;
  icon?: React.ReactNode;
  title: string;
  description?: string;
  checked: boolean;
  onChange: (value: boolean) => void;
}

const SettingSwitchRow: React.FC<SettingSwitchRowProps> = ({
  isDark,
  icon,
  title,
  description,
  checked,
  onChange,
}) => (
  <button
    type="button"
    role="switch"
    aria-checked={checked}
    onClick={() => onChange(!checked)}
    className="w-full min-h-[54px] px-4 py-3 flex items-center justify-between gap-3 text-right cursor-pointer transition-colors hover:opacity-90"
  >
    <div className="flex items-center gap-2.5 min-w-0">
      {icon ? (
        <span className={isDark ? 'text-[#DFBE6A]' : 'text-[#9C7934]'}>{icon}</span>
      ) : null}
      <div className="min-w-0">
        <div
          className={`text-[13px] font-semibold ${
            isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
          }`}
        >
          {title}
        </div>
        {description ? (
          <div
            className={`text-[11px] mt-0.5 ${
              isDark ? 'text-[#9EB5AC]' : 'text-[#5A6762]'
            }`}
          >
            {description}
          </div>
        ) : null}
      </div>
    </div>
    <span
      className={`w-11 h-6 rounded-full p-0.5 transition-colors shrink-0 flex items-center ${
        checked
          ? isDark
            ? 'bg-[#DFBE6A]'
            : 'bg-[#1A2B25]'
          : isDark
          ? 'bg-[#23433A]'
          : 'bg-[#D7D2C6]'
      }`}
    >
      <span
        className={`w-5 h-5 rounded-full transition-transform duration-150 ${
          isDark ? 'bg-[#0A1F18]' : 'bg-[#FFFFFF]'
        } ${checked ? '-translate-x-5' : 'translate-x-0'}`}
      />
    </span>
  </button>
);
