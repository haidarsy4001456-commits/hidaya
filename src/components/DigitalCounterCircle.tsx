import React from 'react';
import { Hand } from 'lucide-react';
import type { NumeralStyle } from '../types/hidaya';
import { formatDigits } from '../services/numerals';

interface DigitalCounterCircleProps {
  dhikrTitle: string;
  displayInCycle: number;
  sessionCount: number;
  target: number;
  numeralStyle: NumeralStyle;
  tapKey: number;
  quickTargets: number[];
  onIncrement: () => void;
  onSelectTarget: (target: number) => void;
}

/**
 * High-performance luxury 3D circular emerald & matte-gold digital counter.
 * Uses GPU-composited layered strokes and lightweight CSS pulse transitions
 * (no CPU-heavy feGaussianBlur or AnimatePresence popLayout) for locked 60-120fps.
 */
export const DigitalCounterCircle: React.FC<DigitalCounterCircleProps> = ({
  dhikrTitle,
  displayInCycle,
  sessionCount,
  target,
  numeralStyle,
  tapKey,
  quickTargets,
  onIncrement,
  onSelectTarget,
}) => {
  const safeTarget = Math.max(1, target);
  const ratio = Math.min(1, Math.max(0, displayInCycle / safeTarget));
  const radius = 114;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference * (1 - ratio);
  const shortDhikrTitle =
    dhikrTitle.length > 34 ? `${dhikrTitle.slice(0, 32)}…` : dhikrTitle;

  return (
    <div className="w-full flex flex-col items-center gap-4 py-1 select-none">
      {/* Active Dhikr Capsule above the Circular Counter */}
      <div className="w-full max-w-xs rounded-full border border-[#D4AF37]/42 bg-gradient-to-b from-[#0E3125] to-[#081D16] px-4 py-2 shadow-[0_8px_18px_-12px_rgba(0,0,0,0.65)] flex items-center justify-center gap-3">
        <span className="h-[1px] flex-1 bg-gradient-to-l from-[#D4AF37]/65 to-transparent" aria-hidden="true" />
        <span className="font-dhikr text-[13px] font-bold text-[#F8F3E6] whitespace-nowrap truncate max-w-[190px]">
          {shortDhikrTitle}
        </span>
        <span className="h-[1px] flex-1 bg-gradient-to-r from-[#D4AF37]/65 to-transparent" aria-hidden="true" />
      </div>

      {/* Large 3D Circular Counter Dial with GPU-Smooth Progress Arc */}
      <button
        type="button"
        onClick={onIncrement}
        aria-label="اضغط لزيادة التسبيح"
        className="relative w-[256px] h-[256px] sm:w-[272px] sm:h-[272px] rounded-full flex items-center justify-center cursor-pointer focus:outline-none active:scale-[0.98] transition-transform duration-100"
      >
        {/* Recessed Emerald Circular Surface with Gold Rim */}
        <span
          aria-hidden="true"
          className="pointer-events-none absolute inset-[6px] rounded-full border border-[#D4AF37]/50 bg-[radial-gradient(circle_at_50%_24%,#194A39_0%,#0B281E_54%,#051510_100%)] shadow-[0_16px_32px_-14px_rgba(0,0,0,0.72),inset_0_2px_8px_rgba(244,220,145,0.14)]"
        />

        {/* Animated Progress Arc (zero CPU blur filter cost) */}
        <svg
          viewBox="0 0 260 260"
          className="pointer-events-none absolute inset-0 w-full h-full -rotate-90"
          aria-hidden="true"
        >
          <defs>
            <linearGradient id="hidaya-circle-arc" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#9AFBD0" />
              <stop offset="48%" stopColor="#35E694" />
              <stop offset="100%" stopColor="#DFBC57" />
            </linearGradient>
          </defs>

          <circle
            cx="130"
            cy="130"
            r="125"
            fill="none"
            stroke="rgba(212,175,55,0.45)"
            strokeWidth="1.2"
          />

          <circle
            cx="130"
            cy="130"
            r={radius}
            fill="none"
            stroke="rgba(26, 68, 54, 0.72)"
            strokeWidth="9.5"
          />

          {ratio > 0 && (
            <circle
              cx="130"
              cy="130"
              r={radius}
              fill="none"
              stroke="#35E694"
              strokeOpacity="0.2"
              strokeWidth="16"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={dashOffset}
              style={{
                transition: 'stroke-dashoffset 220ms cubic-bezier(0.22, 1, 0.36, 1)',
              }}
            />
          )}

          <circle
            cx="130"
            cy="130"
            r={radius}
            fill="none"
            stroke="url(#hidaya-circle-arc)"
            strokeWidth="9.5"
            strokeLinecap="round"
            strokeDasharray={circumference}
            strokeDashoffset={dashOffset}
            style={{
              transition: 'stroke-dashoffset 220ms cubic-bezier(0.22, 1, 0.36, 1)',
            }}
          />
        </svg>

        {/* Inner Dial Contents */}
        <div className="relative z-10 flex flex-col items-center justify-center gap-2 px-6">
          <svg
            viewBox="0 0 80 44"
            className="w-16 h-9 opacity-90"
            fill="none"
            aria-hidden="true"
          >
            <ellipse
              cx="40"
              cy="22"
              rx="25"
              ry="13"
              transform="rotate(-14 40 22)"
              stroke="#E5C56B"
              strokeWidth="1.2"
              strokeDasharray="1 5.5"
              strokeLinecap="round"
            />
            {Array.from({ length: 14 }, (_, i) => {
              const t = (i / 14) * Math.PI * 2;
              const x0 = Math.cos(t) * 25;
              const y0 = Math.sin(t) * 13;
              const rad = (-14 * Math.PI) / 180;
              const x = 40 + x0 * Math.cos(rad) - y0 * Math.sin(rad);
              const y = 22 + x0 * Math.sin(rad) + y0 * Math.cos(rad);
              return (
                <circle
                  key={i}
                  cx={x}
                  cy={y}
                  r={i === 0 ? 3.2 : 2.3}
                  fill={i === 0 ? '#FCE9A8' : '#0E2E24'}
                  stroke="#E8C872"
                  strokeWidth="1.35"
                />
              );
            })}
          </svg>

          <span
            key={tapKey}
            dir="ltr"
            className="block font-bold tabular-nums leading-none text-[#F8F3E6] text-[32px] sm:text-[36px] animate-bead-pulse"
          >
            {formatDigits(displayInCycle, numeralStyle)}
          </span>

          <div className="w-32 flex items-center justify-center gap-2" aria-hidden="true">
            <span className="h-[1px] flex-1 bg-gradient-to-l from-[#D4AF37]/75 to-transparent" />
            <span className="w-2.5 h-2.5 rotate-45 border border-[#E8C872] bg-[#164234]" />
            <span className="h-[1px] flex-1 bg-gradient-to-r from-[#D4AF37]/75 to-transparent" />
          </div>

          <div
            dir="ltr"
            className="text-[12px] font-semibold tracking-wide text-[#DFCE9B] tabular-nums"
          >
            {formatDigits(displayInCycle, numeralStyle)} / {formatDigits(safeTarget, numeralStyle)}
          </div>
        </div>
      </button>

      {/* Tactile Gold-Rimmed «تسبيح» Capsule Tap Button */}
      <button
        type="button"
        onClick={onIncrement}
        aria-label="تسبيح (+1)"
        className="relative w-full max-w-[270px] min-h-[60px] rounded-full p-[2px] bg-gradient-to-b from-[#FCE9A8] via-[#D4AF37] to-[#8F6B1C] shadow-[0_10px_22px_-10px_rgba(0,0,0,0.75)] active:scale-[0.97] transition-transform duration-100 cursor-pointer focus:outline-none"
      >
        <span className="w-full h-full min-h-[56px] rounded-full bg-gradient-to-b from-[#114232] via-[#0B2D22] to-[#061A14] flex items-center justify-center gap-5 px-7">
          <span className="text-[13.5px] font-bold text-[#FAF5E8]">
            تسبيح
          </span>
          <span className="h-7 w-[1px] bg-[#D4AF37]/55" aria-hidden="true" />
          <Hand className="w-6 h-6 text-[#F5E6B8]" />
        </span>
      </button>

      {/* Session Counter & Quick Target Selector */}
      <div className="w-full max-w-xs flex items-center justify-between gap-2 pt-0.5 text-xs">
        <span className="text-[#56635E] dark:text-[#B4C4BD]">
          الجلسة:{' '}
          <span dir="ltr" className="font-semibold text-[#0F3F33] dark:text-[#F4D98C] tabular-nums">
            {formatDigits(sessionCount, numeralStyle)}
          </span>
        </span>
        <div className="flex items-center gap-1.5">
          {quickTargets.map((val) => {
            const active = safeTarget === val;
            return (
              <button
                key={val}
                type="button"
                onClick={() => onSelectTarget(val)}
                dir="ltr"
                className={`min-h-[30px] px-2.5 rounded-full text-xs tabular-nums border cursor-pointer transition-colors ${
                  active
                    ? 'bg-[#0F3F33] text-[#F7F5EF] border-[#D4AF37] dark:bg-[#D4AF37] dark:text-[#082019] font-bold'
                    : 'border-[#D4AF37]/38 text-[#56635E] dark:text-[#E0CFA0] hover:border-[#D4AF37]'
                }`}
              >
                {formatDigits(val, numeralStyle)}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
