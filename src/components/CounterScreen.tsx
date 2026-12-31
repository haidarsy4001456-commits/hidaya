import React, { useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowLeftRight,
  ChevronDown,
  Maximize2,
  Minimize2,
  RotateCcw,
  Square,
  Undo2,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import type { BeadMaterial, CounterDisplayMode } from '../types/hidaya';
import { useApp } from '../context/AppContext';
import {
  ATHKAR_CATEGORY_LABELS,
  BEAD_MATERIAL_META,
  COUNTER_MODE_META,
} from '../services/statsEngine';
import { MechanicalCounter } from './MechanicalCounter';
import { DigitalCounterCircle } from './DigitalCounterCircle';
import { RingCounter } from './RingCounter';
import { formatDigits } from '../services/numerals';

const DISPLAY_MODES: CounterDisplayMode[] = [
  'beads',
  'mechanical',
  'ring',
  'digital',
  'zen',
];

const BEAD_MATERIALS: BeadMaterial[] = [
  'pearl',
  'amber',
  'emerald',
  'aqeeq',
  'obsidian',
  'wood',
];

const QUICK_TARGETS = [33, 66, 100];

export const CounterScreen: React.FC = () => {
  const {
    athkar,
    logs,
    activeDhikr,
    preferences,
    stats,
    morningProgress,
    eveningProgress,
    isPlayingAudio,
    incrementCounter,
    decrementCounter,
    resetCurrentCounter,
    selectDhikr,
    nextDhikr,
    updateActiveTarget,
    playDhikrAudio,
    playSalawatAudioNow,
    setDisplayMode,
    setBeadMaterial,
    updatePreferences,
    setActiveRoute,
    cycleJustCompleted,
  } = useApp();

  const [pickerOpen, setPickerOpen] = useState(false);
  const [confirmResetOpen, setConfirmResetOpen] = useState(false);
  const [zenActive, setZenActive] = useState(false);
  const [tapKey, setTapKey] = useState(0);
  const swipeStartRef = useRef<number | null>(null);

  const target = Math.max(1, activeDhikr.targetCount);
  const sessionCount = preferences.sessionCount;
  const completedCycles = Math.floor(sessionCount / target);
  const progressInCycle = sessionCount % target;
  const displayInCycle =
    sessionCount > 0 && progressInCycle === 0 ? target : progressInCycle;
  const cycleRatio = Math.min(1, displayInCycle / target);

  const mat = BEAD_MATERIAL_META[preferences.beadMaterial];

  const handleTap = (mechanical = false) => {
    setTapKey((k) => k + 1);
    incrementCounter(mechanical);
  };

  const handleSelectMode = (mode: CounterDisplayMode) => {
    setDisplayMode(mode);
    if (mode === 'zen') setZenActive(true);
  };

  const cycleToNextMode = () => {
    const idx = DISPLAY_MODES.indexOf(preferences.counterDisplayMode);
    const next = DISPLAY_MODES[(idx + 1) % DISPLAY_MODES.length];
    if (next === 'zen') {
      setDisplayMode('beads');
    } else {
      setDisplayMode(next);
    }
  };

  const handleBeadPointerDown = (e: React.PointerEvent) => {
    swipeStartRef.current = e.clientX;
  };
  const handleBeadPointerUp = (e: React.PointerEvent) => {
    if (swipeStartRef.current !== null) {
      const delta = Math.abs(e.clientX - swipeStartRef.current);
      if (delta >= 28) {
        handleTap(false);
        swipeStartRef.current = null;
        return;
      }
    }
    swipeStartRef.current = null;
    handleTap(false);
  };

  const necklaceBeads = useMemo(() => {
    const totalSlots = 13;
    return Array.from({ length: totalSlots }, (_, i) => {
      const norm = (i - 6) / 6;
      const angle = norm * 1.18;
      const x = 180 + Math.sin(angle) * 150;
      const y = 36 + Math.cos(angle * 1.18) * 126;
      const beadNum = sessionCount + (i - 6);
      const isCenter = i === 6;
      const isAlt = i % 2 === 1;
      const isLit = beadNum > 0 && beadNum <= sessionCount;
      const r = isCenter ? 19 : isAlt ? 12 : 13.5;
      return { slot: i, x, y, r, isCenter, isAlt, isLit };
    });
  }, [sessionCount]);

  const quickShortcuts = useMemo(() => {
    const wantedIds = [
      'dhikr-salawat',
      'dhikr-istighfar',
      'tasbih-subhanallah',
      'dhikr-la-hawla',
    ];
    const items = wantedIds
      .map((id) => athkar.find((a) => a.id === id))
      .filter((x): x is NonNullable<typeof x> => Boolean(x));
    return items.length > 0 ? items : athkar.slice(0, 4);
  }, [athkar]);

  const numeralStyle = preferences.numeralStyle ?? 'western';

  const todaySalawatCount = useMemo(() => {
    const now = new Date();
    const todayKey = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(
      now.getDate()
    ).padStart(2, '0')}`;
    return logs
      .filter((l) => l.dhikrId === 'dhikr-salawat' && l.dateKey === todayKey)
      .reduce((acc, l) => acc + l.count, 0);
  }, [logs]);

  const dailyDhikrGoal = Math.max(10, preferences.dailyDhikrGoal || 300);
  const dailySalawatGoal = Math.max(10, preferences.dailySalawatGoal || 100);
  const dhikrGoalPct = Math.min(100, Math.round((stats.todayCount / dailyDhikrGoal) * 100));
  const salawatGoalPct = Math.min(100, Math.round((todaySalawatCount / dailySalawatGoal) * 100));

  return (
    <div className="space-y-3.5 md:space-y-4">
      {/* Live Salawat Reminder Bar directly beneath header */}
      <div className="flex justify-center">
        <button
          type="button"
          onClick={() => {
            if (preferences.salawatReminderEnabled) {
              playSalawatAudioNow();
            } else {
              setActiveRoute('reminders');
            }
          }}
          className="min-h-[36px] px-4 rounded-full border border-[#D8B467]/45 bg-[#FFFFFF]/90 dark:bg-[#0D2C23]/90 flex items-center gap-2.5 text-xs text-[#0F3F33] dark:text-[#F1DC9E] shadow-sm hover:border-[#D8B467] transition-colors cursor-pointer"
        >
          <span className="flex items-center gap-[2px] h-3" aria-hidden="true">
            {[0, 1, 2, 3].map((b) => (
              <span
                key={b}
                className={`w-[2px] rounded-full bg-[#B18936] dark:bg-[#E8C87A] ${
                  isPlayingAudio ? 'animate-eq-bar' : ''
                }`}
                style={{
                  height: b === 1 || b === 2 ? '11px' : '6px',
                  animationDelay: `${b * 120}ms`,
                }}
              />
            ))}
          </span>
          <span className="font-medium">
            {preferences.salawatSchedule.enabled
              ? preferences.salawatSchedule.mode === 'interval'
                ? `تذكير الصلاة على النبي ﷺ: كل ${formatDigits(preferences.salawatSchedule.intervalMinutes, numeralStyle)} د`
                : preferences.salawatSchedule.mode === 'fixed_times'
                ? `تذكير الصلاة على النبي ﷺ: ${formatDigits(preferences.salawatSchedule.fixedTimes.length, numeralStyle)} مواعيد ثابتة`
                : 'تذكير الصلاة على النبي ﷺ: عشوائي ذكي'
              : 'تذكير الصلاة على النبي ﷺ: متوقف — اضغط للتفعيل'}
          </span>
        </button>
      </div>

      {/* Ornate Gold-Bordered Active Dhikr Card (Refined, natural typography) */}
      <section className="dhikr-ornate-card rounded-2xl bg-[#FFFFFF]/92 dark:bg-[#0C2A21]/92 px-4 py-4 md:px-6 md:py-5 text-center overflow-hidden">
        <CornerOrnament position="top-right" />
        <CornerOrnament position="top-left" />
        <CornerOrnament position="bottom-right" />
        <CornerOrnament position="bottom-left" />

        <div className="flex flex-col items-center gap-2 relative z-10">
          {activeDhikr.virtue && (
            <span className="text-[11px] font-medium text-[#8C6C2D] dark:text-[#E8C87A]">
              فضل: {activeDhikr.virtue.split('—')[0].trim()}
            </span>
          )}

          <button
            type="button"
            onClick={() => setPickerOpen(true)}
            className="group flex flex-col items-center gap-1 cursor-pointer focus:outline-none max-w-xl"
          >
            <h1 className="font-dhikr text-lg md:text-xl font-semibold leading-relaxed text-[#0F3F33] dark:text-[#FBF5E4]">
              {activeDhikr.text}
            </h1>
            <span className="inline-flex items-center gap-1 text-[11px] text-[#56635E] dark:text-[#A5B8B0] group-hover:text-[#0F3F33] dark:group-hover:text-[#E8C87A] transition-colors">
              {ATHKAR_CATEGORY_LABELS[activeDhikr.category]} · {activeDhikr.source}
              <ChevronDown className="w-3.5 h-3.5" />
            </span>
          </button>

          <button
            type="button"
            onClick={() => playDhikrAudio(activeDhikr)}
            className="gold-listen-btn min-h-[34px] px-5 rounded-full text-xs font-semibold inline-flex items-center gap-2 mt-1 hover:brightness-105 active:scale-95 transition-all cursor-pointer"
          >
            {isPlayingAudio ? (
              <>
                <Square className="w-3 h-3 fill-current" />
                <span>إيقاف</span>
              </>
            ) : (
              <>
                <span className="flex items-center gap-[2px] h-3" aria-hidden="true">
                  <span className="w-[2px] h-1.5 bg-current rounded-full" />
                  <span className="w-[2px] h-3 bg-current rounded-full" />
                  <span className="w-[2px] h-2 bg-current rounded-full" />
                </span>
                <span>استمع</span>
              </>
            )}
          </button>
        </div>
      </section>

      {/* Mode Switcher Tabs (5 Modes, New Mechanical Ring First as Default) */}
      <div
        role="tablist"
        aria-label="أنماط عرض العداد"
        className="flex items-center justify-center gap-1.5 overflow-x-auto pb-0.5 no-scrollbar"
      >
        {DISPLAY_MODES.map((mode) => {
          const active = preferences.counterDisplayMode === mode;
          return (
            <button
              key={mode}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => handleSelectMode(mode)}
              className={`min-h-[34px] px-3 rounded-full text-xs whitespace-nowrap shrink-0 border transition-colors cursor-pointer ${
                active
                  ? 'bg-[#0F3F33] text-[#F7F5EF] border-[#D8B467] dark:bg-[#D8B467]/18 dark:text-[#F3D78D] dark:border-[#D8B467]/75 font-semibold'
                  : 'bg-[#FFFFFF]/70 dark:bg-[#0D2C23]/75 border-[#0F3F33]/12 dark:border-[#D8B467]/20 text-[#56635E] dark:text-[#A5B8B0] hover:text-[#0F3F33] dark:hover:text-[#F6F1E4]'
              }`}
            >
              {mode === 'beads'
                ? 'المسبحة الافتراضية'
                : mode === 'digital'
                ? 'العداد الرقمي'
                : mode === 'mechanical'
                ? 'خاتم التسبيح'
                : COUNTER_MODE_META[mode].label}
            </button>
          );
        })}
      </div>

      {/* Main Counter Stage */}
      <section className="relative flex flex-col items-center gap-3.5 pt-1">
        <AnimatePresence>
          {cycleJustCompleted > 0 && (
            <motion.div
              key={cycleJustCompleted}
              initial={{ opacity: 0.4, scale: 0.98 }}
              animate={{ opacity: 0, scale: 1.02 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.55 }}
              className="pointer-events-none absolute inset-0 border-2 border-[#E0BF73] rounded-3xl"
            />
          )}
        </AnimatePresence>

        {/* Action Row matching previous main UI */}
        <div className="w-full flex items-center justify-between gap-2 text-xs">
          <button
            type="button"
            onClick={nextDhikr}
            className="min-h-[34px] px-3 rounded-xl border border-[#D8B467]/40 bg-[#FFFFFF]/80 dark:bg-[#0D2C23]/85 text-[#0F3F33] dark:text-[#F1DC9E] font-medium inline-flex items-center gap-1.5 hover:border-[#D8B467] cursor-pointer"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>الورد التالي</span>
          </button>

          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setConfirmResetOpen(true)}
              disabled={sessionCount <= 0}
              className="min-h-[34px] px-3 rounded-xl border border-[#0F3F33]/15 dark:border-[#D8B467]/30 bg-[#FFFFFF]/80 dark:bg-[#0D2C23]/85 text-[#1C2623] dark:text-[#F6F1E4] inline-flex items-center gap-1.5 disabled:opacity-40 cursor-pointer"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>تصفير</span>
            </button>

            <button
              type="button"
              onClick={cycleToNextMode}
              className="hidden sm:inline-flex min-h-[34px] px-3 rounded-xl border border-[#0F3F33]/15 dark:border-[#D8B467]/30 bg-[#FFFFFF]/80 dark:bg-[#0D2C23]/85 text-[#1C2623] dark:text-[#F6F1E4] items-center gap-1.5 cursor-pointer"
            >
              <ArrowLeftRight className="w-3.5 h-3.5" />
              <span>تبديل النمط</span>
            </button>

            <button
              type="button"
              onClick={decrementCounter}
              disabled={sessionCount <= 0}
              className="min-h-[34px] px-3 rounded-xl border border-[#0F3F33]/15 dark:border-[#D8B467]/30 bg-[#FFFFFF]/80 dark:bg-[#0D2C23]/85 text-[#1C2623] dark:text-[#F6F1E4] inline-flex items-center gap-1.5 disabled:opacity-40 cursor-pointer"
            >
              <Undo2 className="w-3.5 h-3.5" />
              <span>تراجع (-1)</span>
            </button>
          </div>
        </div>

        {/* 1. NEW MECHANICAL TALLY RING (placed exactly in the old counter slot) */}
        {preferences.counterDisplayMode === 'mechanical' && (
          <div className="py-1 w-full flex justify-center">
            <MechanicalCounter
              count={sessionCount}
              target={target}
              completedCycles={completedCycles}
              numeralStyle={numeralStyle}
              finish={preferences.ringFinish}
              onSelectFinish={(ringFinish) => updatePreferences({ ringFinish })}
              onIncrement={() => handleTap(true)}
              onRequestReset={() => setConfirmResetOpen(true)}
              tapKey={tapKey}
            />
          </div>
        )}

        {/* 2. VIRTUAL BEADS MODE */}
        {preferences.counterDisplayMode === 'beads' && (
          <div className="w-full flex flex-col items-center gap-2">
            <div
              onPointerDown={handleBeadPointerDown}
              onPointerUp={handleBeadPointerUp}
              role="button"
              tabIndex={0}
              aria-label="انقر أو اسحب حبات المسبحة للذكر"
              onKeyDown={(e) => {
                if (e.key === 'Enter') handleTap(false);
              }}
              className="relative w-full max-w-lg h-[200px] md:h-[225px] select-none touch-pan-y cursor-pointer flex items-center justify-center"
            >
              <div className="absolute top-6 flex flex-col items-center gap-1 z-10 pointer-events-none">
                <div className="golden-led-box rounded-xl bg-[#092119]/92 px-4 py-1.5 text-center">
                  <span
                    key={tapKey}
                    dir="ltr"
                    className="block text-2xl font-semibold font-mono-tabular text-[#F3D78D] leading-none animate-bead-pulse"
                  >
                    {formatDigits(String(displayInCycle).padStart(3, '0'), numeralStyle)}
                  </span>
                  <span className="block text-[10px] text-[#C8B88A] mt-0.5">
                    العد الحالي
                  </span>
                </div>
                <span
                  dir="ltr"
                  className="text-[11px] font-medium px-2.5 py-0.5 rounded-full border border-[#D8B467]/40 bg-[#FFFFFF]/85 dark:bg-[#0B261E]/90 text-[#0F3F33] dark:text-[#E8C87A] tabular-nums"
                >
                  {formatDigits(displayInCycle, numeralStyle)} / {formatDigits(target, numeralStyle)}
                </span>
              </div>

              <svg
                viewBox="0 0 360 205"
                className="w-full h-full overflow-visible"
                aria-hidden="true"
              >
                <defs>
                  <radialGradient id="hidaya-bead-main" cx="32%" cy="26%" r="72%">
                    <stop offset="0%" stopColor={mat.gradientFrom} />
                    <stop offset="56%" stopColor={mat.gradientVia} />
                    <stop offset="100%" stopColor={mat.gradientTo} />
                  </radialGradient>
                  <radialGradient id="hidaya-bead-alt" cx="32%" cy="26%" r="72%">
                    <stop offset="0%" stopColor={mat.altFrom} />
                    <stop offset="56%" stopColor={mat.altVia} />
                    <stop offset="100%" stopColor={mat.altTo} />
                  </radialGradient>
                </defs>

                <path
                  d="M 40 34 Q 180 282 320 34"
                  fill="none"
                  stroke={mat.stringColor}
                  strokeWidth="2.4"
                  strokeOpacity="0.65"
                />
                <path
                  d="M 105 112 Q 180 144 255 112"
                  fill="none"
                  stroke="rgba(216,180,103,0.2)"
                  strokeWidth="5"
                  strokeLinecap="round"
                />
                <path
                  d="M 105 112 Q 180 144 255 112"
                  fill="none"
                  stroke="#E8C87A"
                  strokeWidth="5"
                  strokeLinecap="round"
                  pathLength={100}
                  strokeDasharray={100}
                  strokeDashoffset={100 - cycleRatio * 100}
                  style={{ transition: 'stroke-dashoffset 180ms ease-out' }}
                />
                <circle cx="180" cy="162" r="30" fill={mat.activeGlow} opacity={0.32} />

                {necklaceBeads.map((b) => (
                  <g
                    key={b.slot}
                    transform={`translate(${b.x}, ${b.y})`}
                    style={{ transition: 'transform 160ms cubic-bezier(0.16,1,0.3,1)' }}
                    opacity={b.isCenter ? 1 : b.isLit ? 0.98 : 0.78}
                  >
                    {b.isCenter && (
                      <circle
                        r={b.r + 4.5}
                        fill="none"
                        stroke="#E0BF73"
                        strokeWidth="1.5"
                        strokeDasharray="4 3"
                        opacity={0.85}
                      />
                    )}
                    <circle
                      r={b.r}
                      fill={b.isAlt && !b.isCenter ? 'url(#hidaya-bead-alt)' : 'url(#hidaya-bead-main)'}
                      stroke={b.isCenter ? '#E8C87A' : 'rgba(216,180,103,0.35)'}
                      strokeWidth={b.isCenter ? 2 : 0.8}
                    />
                    <ellipse
                      cx={-b.r * 0.28}
                      cy={-b.r * 0.3}
                      rx={b.r * 0.32}
                      ry={b.r * 0.19}
                      fill={mat.specHighlight}
                      transform="rotate(-24)"
                    />
                  </g>
                ))}
              </svg>
            </div>
            <p className="text-xs text-[#56635E] dark:text-[#A5B8B0]">
              انقر أو اسحب حبات المسبحة للذكر (+1)
            </p>
          </div>
        )}

        {/* 3. NEW LUXURY 3D CIRCULAR DIGITAL COUNTER MODE */}
        {preferences.counterDisplayMode === 'digital' && (
          <DigitalCounterCircle
            dhikrTitle={activeDhikr.text}
            displayInCycle={displayInCycle}
            sessionCount={sessionCount}
            target={target}
            numeralStyle={numeralStyle}
            tapKey={tapKey}
            quickTargets={QUICK_TARGETS}
            onIncrement={() => handleTap(false)}
            onSelectTarget={updateActiveTarget}
          />
        )}

        {/* 4. LUXURY ASTROLABE RING MODE */}
        {preferences.counterDisplayMode === 'ring' && (
          <div className="py-1.5 flex flex-col items-center">
            <RingCounter
              displayInCycle={displayInCycle}
              target={target}
              completedCycles={completedCycles}
              numeralStyle={numeralStyle}
              tapKey={tapKey}
              onIncrement={() => handleTap(false)}
            />
          </div>
        )}

        {/* 5. ZEN LAUNCHER */}
        {preferences.counterDisplayMode === 'zen' && !zenActive && (
          <div className="flex flex-col items-center gap-3 py-6 text-center">
            <div dir="ltr" className="text-2xl font-semibold font-mono-tabular text-[#0F3F33] dark:text-[#F4D98C]">
              {formatDigits(displayInCycle, numeralStyle)}
            </div>
            <p className="text-xs text-[#56635E] dark:text-[#A5B8B0] max-w-xs">
              وضع التركيز يخفي جميع العناصر لإبقاء الذكر والعدد فقط في منتصف الشاشة.
            </p>
            <button
              type="button"
              onClick={() => setZenActive(true)}
              className="gold-listen-btn min-h-[40px] px-5 rounded-full text-xs font-semibold inline-flex items-center gap-2 cursor-pointer"
            >
              <Maximize2 className="w-4 h-4" />
              دخول وضع التركيز الكامل
            </button>
          </div>
        )}

        {/* Large Embossed Golden Medallion Tap Button (shown on beads, ring; digital has its own pill button) */}
        {(preferences.counterDisplayMode === 'beads' ||
          preferences.counterDisplayMode === 'ring') && (
          <div className="py-1.5 flex flex-col items-center">
            <button
              type="button"
              onClick={() => handleTap(false)}
              aria-label="اضغط للذكر (+1)"
              className="gold-medallion-btn w-28 h-28 md:w-32 md:h-32 rounded-full flex flex-col items-center justify-center text-[#1B251F] border-2 border-[#FFF1C7]/60 transition-transform duration-75 cursor-pointer select-none focus:outline-none"
            >
              <span className="text-sm font-bold leading-tight">اضغط</span>
              <span className="text-xs font-semibold leading-tight">
                {preferences.counterDisplayMode === 'beads' ? 'للتسبيح' : 'للذكر'}
              </span>
              <span dir="ltr" className="text-xs font-mono-tabular font-bold mt-0.5">
                +1
              </span>
            </button>
          </div>
        )}
      </section>

      {/* 3 Compact KPI Strip matching previous main interface */}
      <section className="grid grid-cols-3 gap-2.5 md:gap-3">
        <MiniKpi label="سلسلة الالتزام" value={`${formatDigits(stats.currentStreak, numeralStyle)} أيام`} />
        <MiniKpi label="إجمالي اليوم" value={formatDigits(stats.todayCount, numeralStyle)} />
        <MiniKpi label="الأوراد المكتملة" value={formatDigits(completedCycles + stats.totalCycles, numeralStyle)} />
      </section>

      {/* Compact Daily Spiritual Goals & Morning/Evening Wird Snapshot */}
      <section className="rounded-2xl border border-[#D8B467]/30 bg-[#FFFFFF]/82 dark:bg-[#0C2920]/85 p-3 space-y-2.5">
        <div className="grid grid-cols-2 gap-3">
          <div className="space-y-1">
            <div className="flex items-center justify-between text-[11px]">
              <span className="font-medium text-[#4C5C57] dark:text-[#C4D3CC]">هدف الذكر اليومي</span>
              <span dir="ltr" className="font-mono-tabular font-semibold text-[#0F3F33] dark:text-[#F4D98C]">
                {formatDigits(stats.todayCount, numeralStyle)} / {formatDigits(dailyDhikrGoal, numeralStyle)}
              </span>
            </div>
            <div dir="ltr" className="h-1.5 w-full rounded-full bg-[#E5DEC9] dark:bg-[#173B30] overflow-hidden">
              <div
                className="h-full rounded-full bg-[#0F3F33] dark:bg-[#E0BF73] transition-all duration-200"
                style={{ width: `${dhikrGoalPct}%` }}
              />
            </div>
          </div>

          <div className="space-y-1">
            <div className="flex items-center justify-between text-[11px]">
              <span className="font-medium text-[#4C5C57] dark:text-[#C4D3CC]">الصلاة على النبي ﷺ</span>
              <span dir="ltr" className="font-mono-tabular font-semibold text-[#0F3F33] dark:text-[#F4D98C]">
                {formatDigits(todaySalawatCount, numeralStyle)} / {formatDigits(dailySalawatGoal, numeralStyle)}
              </span>
            </div>
            <div dir="ltr" className="h-1.5 w-full rounded-full bg-[#E5DEC9] dark:bg-[#173B30] overflow-hidden">
              <div
                className="h-full rounded-full bg-[#B18936] dark:bg-[#F3D78D] transition-all duration-200"
                style={{ width: `${salawatGoalPct}%` }}
              />
            </div>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2 pt-1 border-t border-[#0F3F33]/8 dark:border-[#D8B467]/15">
          <button
            type="button"
            onClick={() => {
              if (morningProgress.nextIncompleteDhikrId) {
                selectDhikr(morningProgress.nextIncompleteDhikrId, false);
              }
            }}
            className="min-h-[34px] px-2.5 rounded-xl bg-[#F5F2E8]/80 dark:bg-[#12362B] hover:border-[#D8B467] border border-transparent flex items-center justify-between text-[11px] cursor-pointer transition-colors"
          >
            <span className="font-semibold text-[#0F3F33] dark:text-[#F1DC9E]">أذكار الصباح</span>
            <span dir="ltr" className="font-mono-tabular font-semibold text-[#8C6C2D] dark:text-[#E8C87A]">
              {formatDigits(morningProgress.percent, numeralStyle)}%
            </span>
          </button>

          <button
            type="button"
            onClick={() => {
              if (eveningProgress.nextIncompleteDhikrId) {
                selectDhikr(eveningProgress.nextIncompleteDhikrId, false);
              }
            }}
            className="min-h-[34px] px-2.5 rounded-xl bg-[#F5F2E8]/80 dark:bg-[#12362B] hover:border-[#D8B467] border border-transparent flex items-center justify-between text-[11px] cursor-pointer transition-colors"
          >
            <span className="font-semibold text-[#0F3F33] dark:text-[#F1DC9E]">أذكار المساء</span>
            <span dir="ltr" className="font-mono-tabular font-semibold text-[#8C6C2D] dark:text-[#E8C87A]">
              {formatDigits(eveningProgress.percent, numeralStyle)}%
            </span>
          </button>
        </div>
      </section>

      {/* Bead Material Strip (in Beads mode) OR Quick Dhikr Shortcut Chips */}
      {preferences.counterDisplayMode === 'beads' ? (
        <div className="flex items-center justify-center flex-wrap gap-2 pt-0.5">
          <span className="text-xs font-medium text-[#56635E] dark:text-[#A5B8B0]">
            خامة الحبات:
          </span>
          {BEAD_MATERIALS.map((id) => {
            const style = BEAD_MATERIAL_META[id];
            const selected = preferences.beadMaterial === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setBeadMaterial(id)}
                className={`min-h-[32px] px-3 rounded-full border text-xs font-medium flex items-center gap-1.5 transition-colors cursor-pointer ${
                  selected
                    ? 'border-[#E0BF73] bg-[#0F3F33] text-[#F7F5EF] dark:bg-[#D8B467]/18 dark:text-[#F4D98C]'
                    : 'border-[#0F3F33]/14 dark:border-[#D8B467]/22 bg-[#FFFFFF]/70 dark:bg-[#0D2C23]/75 text-[#4C5C57] dark:text-[#C4D3CC]'
                }`}
              >
                <span
                  className="w-2.5 h-2.5 rounded-full border border-black/20 shrink-0"
                  style={{
                    background: `radial-gradient(circle at 30% 30%, ${style.gradientFrom}, ${style.gradientVia}, ${style.gradientTo})`,
                  }}
                />
                {style.label}
              </button>
            );
          })}
        </div>
      ) : (
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 no-scrollbar">
          {quickShortcuts.map((item) => {
            const shortLabel =
              item.id === 'dhikr-salawat'
                ? 'الصلاة على النبي'
                : item.id === 'dhikr-istighfar'
                ? 'الاستغفار'
                : item.id === 'tasbih-subhanallah'
                ? 'سبحان الله'
                : item.id === 'dhikr-la-hawla'
                ? 'لا حول ولا قوة إلا بالله'
                : item.text.slice(0, 18);
            const active = item.id === activeDhikr.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => selectDhikr(item.id, false)}
                className={`min-h-[32px] px-3 rounded-full border text-xs whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                  active
                    ? 'bg-[#0F3F33] text-[#F7F5EF] border-[#D8B467] dark:bg-[#D8B467]/18 dark:text-[#F4D98C] font-semibold'
                    : 'bg-[#FFFFFF]/75 dark:bg-[#0D2C23]/75 border-[#0F3F33]/12 dark:border-[#D8B467]/22 text-[#4C5C57] dark:text-[#B8C8C0]'
                }`}
              >
                {shortLabel}
              </button>
            );
          })}
          <button
            type="button"
            onClick={() => setActiveRoute('athkar')}
            className="min-h-[32px] px-3 rounded-full border border-[#D8B467]/45 text-xs whitespace-nowrap shrink-0 text-[#8C6C2D] dark:text-[#E8C87A] font-medium cursor-pointer"
          >
            + ذكر مخصص
          </button>
        </div>
      )}

      {/* Quick Dhikr Picker Modal */}
      <AnimatePresence>
        {pickerOpen && (
          <div
            className="fixed inset-0 z-50 flex items-end md:items-center justify-center p-0 md:p-4"
            role="dialog"
            aria-modal="true"
            aria-label="اختر الذكر"
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setPickerOpen(false)}
              className="absolute inset-0 bg-[#05140F]/70 backdrop-blur-[2px]"
            />
            <motion.div
              initial={{ y: 36, opacity: 0 }}
              animate={{ y: 0, opacity: 1 }}
              exit={{ y: 24, opacity: 0 }}
              transition={{ duration: 0.16 }}
              className="relative w-full md:max-w-lg max-h-[80vh] bg-[#FFFFFF] dark:bg-[#0D2C23] rounded-t-3xl md:rounded-2xl border border-[#D8B467]/40 flex flex-col overflow-hidden"
            >
              <div className="px-5 py-3.5 border-b border-[#0F3F33]/10 dark:border-[#D8B467]/18 flex items-center justify-between">
                <h2 className="text-sm font-semibold text-[#0F3F33] dark:text-[#F4D98C]">
                  تبديل الذكر النشط
                </h2>
                <button
                  type="button"
                  onClick={() => setPickerOpen(false)}
                  aria-label="إغلاق"
                  className="w-9 h-9 rounded-xl flex items-center justify-center hover:bg-[#ECE6D6] dark:hover:bg-[#143A2E] cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <div className="overflow-y-auto p-3 space-y-1.5">
                {athkar.map((item) => {
                  const selected = item.id === activeDhikr.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        selectDhikr(item.id, false);
                        setPickerOpen(false);
                      }}
                      className={`w-full text-right p-3 rounded-xl border transition-colors cursor-pointer ${
                        selected
                          ? 'bg-[#E9F3EF] border-[#0F3F33]/30 dark:bg-[#143A2E] dark:border-[#D8B467]/55'
                          : 'bg-transparent border-transparent hover:bg-[#F5F2E8] dark:hover:bg-[#143A2E]/60'
                      }`}
                    >
                      <div className="font-dhikr text-base font-medium text-[#1C2623] dark:text-[#FBF5E4] leading-relaxed">
                        {item.text}
                      </div>
                      <div className="text-xs text-[#56635E] dark:text-[#A5B8B0] mt-1 tabular-nums">
                        {ATHKAR_CATEGORY_LABELS[item.category]} · الهدف {formatDigits(item.targetCount, numeralStyle)} ·{' '}
                        {item.source}
                      </div>
                    </button>
                  );
                })}
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>

      {/* Reset Confirmation Modal */}
      <AnimatePresence>
        {confirmResetOpen && (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center p-4"
            role="dialog"
            aria-modal="true"
            aria-label="تأكيد تصفير الجلسة"
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setConfirmResetOpen(false)}
              className="absolute inset-0 bg-[#05140F]/70"
            />
            <motion.div
              initial={{ scale: 0.96, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.96, opacity: 0 }}
              transition={{ duration: 0.14 }}
              className="relative w-full max-w-sm rounded-2xl border border-[#D8B467]/40 bg-[#FFFFFF] dark:bg-[#0D2C23] p-5 space-y-4"
            >
              <h2 className="text-sm font-semibold text-[#0F3F33] dark:text-[#F4D98C]">
                تصفير عداد الجلسة الحالية؟
              </h2>
              <p className="text-xs text-[#56635E] dark:text-[#A5B8B0] leading-relaxed">
                سيُصفَّر عداد الشاشة فقط، وتبقى جميع تسبيحاتك السابقة محفوظة في الإحصائيات وسلسلة الأيام.
              </p>
              <div className="grid grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={() => setConfirmResetOpen(false)}
                  className="min-h-[40px] rounded-xl border border-[#0F3F33]/15 dark:border-[#D8B467]/30 text-xs font-medium cursor-pointer"
                >
                  إلغاء
                </button>
                <button
                  type="button"
                  onClick={() => {
                    resetCurrentCounter();
                    setConfirmResetOpen(false);
                  }}
                  className="min-h-[40px] rounded-xl bg-[#0F3F33] text-[#F7F5EF] dark:bg-[#E0BF73] dark:text-[#082019] text-xs font-semibold cursor-pointer"
                >
                  نعم، صفّر
                </button>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>

      {/* Fullscreen Zen Mode Overlay */}
      <AnimatePresence>
        {zenActive && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.16 }}
            className="fixed inset-0 z-50 hidaya-lattice-bg bg-[#071A14] text-[#FBF5E4] flex flex-col justify-between p-6 md:p-10 select-none"
          >
            <div className="flex items-center justify-between">
              <span className="text-xs text-[#E0BF73]">وضع التركيز</span>
              <button
                type="button"
                onClick={() => setZenActive(false)}
                className="min-h-[40px] px-4 rounded-full border border-[#D8B467]/40 text-xs text-[#F6F1E4] flex items-center gap-2 hover:bg-[#123329] cursor-pointer"
              >
                <Minimize2 className="w-3.5 h-3.5 text-[#E0BF73]" />
                خروج
              </button>
            </div>
            <button
              type="button"
              onClick={() => handleTap(false)}
              aria-label="المس للتسبيح"
              className="flex-1 flex flex-col items-center justify-center gap-6 text-center cursor-pointer focus:outline-none"
            >
              <p className="font-dhikr text-lg md:text-xl font-medium leading-relaxed max-w-xl text-[#FBF5E4]/95">
                {activeDhikr.text}
              </p>
              <div
                key={tapKey}
                dir="ltr"
                className="text-3xl md:text-4xl font-semibold font-mono-tabular leading-none text-[#F4D98C] animate-bead-pulse"
              >
                {formatDigits(displayInCycle, numeralStyle)}
              </div>
              <div dir="ltr" className="text-xs text-[#A5B8B0] tabular-nums">
                {formatDigits(displayInCycle, numeralStyle)} / {formatDigits(target, numeralStyle)}
              </div>
            </button>
            <div className="flex items-center justify-between gap-4">
              <button
                type="button"
                onClick={decrementCounter}
                disabled={sessionCount <= 0}
                className="min-h-[42px] px-4 rounded-full border border-[#D8B467]/30 text-xs text-[#F6F1E4] disabled:opacity-30 cursor-pointer"
              >
                تراجع -1
              </button>
              <button
                type="button"
                onClick={() => updatePreferences({ soundEnabled: !preferences.soundEnabled })}
                className="min-h-[42px] w-11 rounded-full border border-[#D8B467]/30 flex items-center justify-center text-[#E0BF73] cursor-pointer"
                aria-label="تبديل الصوت"
              >
                {preferences.soundEnabled ? (
                  <Volume2 className="w-4 h-4" />
                ) : (
                  <VolumeX className="w-4 h-4 opacity-60" />
                )}
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

const MiniKpi: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div className="rounded-xl border border-[#D8B467]/35 bg-[#FFFFFF]/88 dark:bg-[#0D2C23]/88 px-2.5 py-2 text-center">
    <div className="text-[10px] md:text-xs text-[#56635E] dark:text-[#A5B8B0] leading-tight">
      {label}
    </div>
    <div
      dir="ltr"
      className="text-sm font-semibold font-mono-tabular text-[#0F3F33] dark:text-[#F4D98C] mt-0.5"
    >
      {value}
    </div>
  </div>
);

const CornerOrnament: React.FC<{
  position: 'top-right' | 'top-left' | 'bottom-right' | 'bottom-left';
}> = ({ position }) => {
  const posClass =
    position === 'top-right'
      ? 'top-1.5 right-1.5'
      : position === 'top-left'
      ? 'top-1.5 left-1.5 -scale-x-100'
      : position === 'bottom-right'
      ? 'bottom-1.5 right-1.5 -scale-y-100'
      : 'bottom-1.5 left-1.5 -scale-x-100 -scale-y-100';

  return (
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      className={`pointer-events-none absolute ${posClass} text-[#D8B467]/55`}
      aria-hidden="true"
    >
      <path
        d="M22 2H10C5.6 2 2 5.6 2 10V22M22 6H12C8.7 6 6 8.7 6 12V22"
        stroke="currentColor"
        strokeWidth="1.2"
      />
      <circle cx="10" cy="10" r="1.4" fill="currentColor" />
    </svg>
  );
};
