import React from 'react';
import type { NumeralStyle } from '../types/hidaya';
import { formatDigits } from '../services/numerals';

interface RingCounterProps {
  displayInCycle: number;
  target: number;
  completedCycles: number;
  numeralStyle: NumeralStyle;
  tapKey: number;
  onIncrement: () => void;
}

/**
 * Refined, ultra-smooth minimalist luxury Ring Counter.
 * Clean double emerald-gold bezel, calibrated matte-gold arc, quiet recessed
 * center, crisp balanced numerals, and zero heavy SVG filters for locked 60-120fps.
 */
export const RingCounter: React.FC<RingCounterProps> = ({
  displayInCycle,
  target,
  completedCycles,
  numeralStyle,
  tapKey,
  onIncrement,
}) => {
  const safeTarget = Math.max(1, target);
  const ratio = Math.min(1, Math.max(0, displayInCycle / safeTarget));
  const percent = Math.round(ratio * 100);

  const radius = 104;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference * (1 - ratio);

  return (
    <button
      type="button"
      onClick={onIncrement}
      aria-label="اضغط للتسبيح"
      className="relative w-[240px] h-[240px] sm:w-[258px] sm:h-[258px] rounded-full flex items-center justify-center cursor-pointer select-none focus:outline-none active:scale-[0.975] transition-transform duration-100"
    >
      {/* Clean sculpted circular emerald dial */}
      <span
        aria-hidden="true"
        className="pointer-events-none absolute inset-[6px] rounded-full border border-[#D4AF37]/42 bg-[radial-gradient(circle_at_50%_22%,#174637_0%,#0B261E_58%,#061611_100%)] shadow-[0_14px_30px_-14px_rgba(0,0,0,0.65),inset_0_1px_0_rgba(248,229,165,0.2)]"
      />

      {/* Lightweight GPU-friendly SVG progress ring (no expensive blur filters) */}
      <svg
        viewBox="0 0 240 240"
        className="pointer-events-none absolute inset-0 w-full h-full -rotate-90"
        aria-hidden="true"
      >
        <defs>
          <linearGradient id="hidaya-ring-matte-gold" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#F6E2A2" />
            <stop offset="52%" stopColor="#D4AF37" />
            <stop offset="100%" stopColor="#A98220" />
          </linearGradient>
        </defs>

        {/* Fine outer metallic rim */}
        <circle
          cx="120"
          cy="120"
          r="116"
          fill="none"
          stroke="rgba(212,175,55,0.24)"
          strokeWidth="1"
        />

        {/* Calm recessed track */}
        <circle
          cx="120"
          cy="120"
          r={radius}
          fill="none"
          stroke="rgba(22,60,48,0.8)"
          strokeWidth="10"
        />

        {/* Soft layered halo stroke (GPU-composited, zero CPU filter cost) */}
        {ratio > 0 && (
          <circle
            cx="120"
            cy="120"
            r={radius}
            fill="none"
            stroke="#E5C464"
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

        {/* Primary crisp matte-gold progress arc */}
        <circle
          cx="120"
          cy="120"
          r={radius}
          fill="none"
          stroke="url(#hidaya-ring-matte-gold)"
          strokeWidth="10"
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={dashOffset}
          style={{
            transition: 'stroke-dashoffset 220ms cubic-bezier(0.22, 1, 0.36, 1)',
          }}
        />
      </svg>

      {/* Calm, centered typography */}
      <div className="relative z-10 flex flex-col items-center justify-center gap-1.5">
        <span
          key={tapKey}
          dir="ltr"
          className="text-[30px] sm:text-[34px] font-bold tabular-nums leading-none text-[#F7F2E4] animate-bead-pulse"
        >
          {formatDigits(displayInCycle, numeralStyle)}
        </span>

        <span
          aria-hidden="true"
          className="w-14 h-[1px] bg-gradient-to-r from-transparent via-[#D4AF37]/65 to-transparent my-0.5"
        />

        <span dir="ltr" className="text-[11px] font-semibold tabular-nums text-[#E5CF8B]">
          {formatDigits(displayInCycle, numeralStyle)} / {formatDigits(safeTarget, numeralStyle)}
        </span>

        <span className="text-[10px] text-[#9FB4AC] tabular-nums">
          {formatDigits(percent, numeralStyle)}%
          {completedCycles > 0 && ` · الدورة ${formatDigits(completedCycles + 1, numeralStyle)}`}
        </span>
      </div>
    </button>
  );
};
