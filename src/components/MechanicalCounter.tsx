import React, { useMemo, useState } from 'react';
import { Lock, Unlock } from 'lucide-react';
import type { NumeralStyle, RingFinish } from '../types/hidaya';
import { formatDigits } from '../services/numerals';

interface MechanicalCounterProps {
  count: number;
  target: number;
  completedCycles: number;
  numeralStyle?: NumeralStyle;
  finish?: RingFinish;
  onSelectFinish?: (finish: RingFinish) => void;
  onIncrement: () => void;
  onRequestReset: () => void;
  tapKey: number;
}

const FINISH_PALETTES: Record<
  RingFinish,
  {
    label: string;
    swatch: string;
    bodyTop: string;
    bodyMid: string;
    bodyLow: string;
    bodyBase: string;
    bodyStroke: string;
    sheen: string;
    strapTop: string;
    strapMid: string;
    strapLow: string;
    strapStroke: string;
    socketFill: string;
    socketStroke: string;
  }
> = {
  emerald: {
    label: 'زمردي',
    swatch: '#164536',
    bodyTop: '#1F5544',
    bodyMid: '#112E24',
    bodyLow: '#0A1A14',
    bodyBase: '#06110D',
    bodyStroke: '#285F4C',
    sheen: 'rgba(130, 200, 174, 0.28)',
    strapTop: '#0B1E18',
    strapMid: '#163A2E',
    strapLow: '#081511',
    strapStroke: '#1E4A3B',
    socketFill: '#05100C',
    socketStroke: '#235948',
  },
  obsidian: {
    label: 'سبج فاخر',
    swatch: '#262C30',
    bodyTop: '#3B4348',
    bodyMid: '#1E2326',
    bodyLow: '#111416',
    bodyBase: '#080A0B',
    bodyStroke: '#4D575E',
    sheen: 'rgba(210, 224, 232, 0.22)',
    strapTop: '#111416',
    strapMid: '#24292D',
    strapLow: '#0C0F11',
    strapStroke: '#384046',
    socketFill: '#090B0C',
    socketStroke: '#465056',
  },
  ivory: {
    label: 'عاجي ملكي',
    swatch: '#E5DCC6',
    bodyTop: '#FAF5E8',
    bodyMid: '#E3D7BD',
    bodyLow: '#C7B692',
    bodyBase: '#9F8D6A',
    bodyStroke: '#D4B776',
    sheen: 'rgba(255, 255, 255, 0.55)',
    strapTop: '#CFC0A0',
    strapMid: '#E4D9C1',
    strapLow: '#B8A684',
    strapStroke: '#CBB891',
    socketFill: '#8F7D5B',
    socketStroke: '#E8CFA0',
  },
};

/**
 * 7-segment display map for authentic Makkah-style recessed LCD digits.
 */
const SEGMENTS_BY_DIGIT: Record<string, number[]> = {
  '0': [1, 1, 1, 1, 1, 1, 0],
  '1': [0, 1, 1, 0, 0, 0, 0],
  '2': [1, 1, 0, 1, 1, 0, 1],
  '3': [1, 1, 1, 1, 0, 0, 1],
  '4': [0, 1, 1, 0, 0, 1, 1],
  '5': [1, 0, 1, 1, 0, 1, 1],
  '6': [1, 0, 1, 1, 1, 1, 1],
  '7': [1, 1, 1, 0, 0, 0, 0],
  '8': [1, 1, 1, 1, 1, 1, 1],
  '9': [1, 1, 1, 1, 0, 1, 1],
};

function SevenSegmentDigit({
  digit,
  x,
  y,
}: {
  digit: string | null;
  x: number;
  y: number;
}) {
  const active = digit ? SEGMENTS_BY_DIGIT[digit] ?? [0, 0, 0, 0, 0, 0, 0] : [0, 0, 0, 0, 0, 0, 0];
  const onColor = '#F4CF6D';
  const offColor = 'rgba(212, 175, 55, 0.10)';

  const segPaths = [
    `M ${x + 4} ${y} H ${x + 21} L ${x + 23} ${y + 2} L ${x + 20} ${y + 5} H ${x + 5} L ${x + 2} ${y + 2} Z`,
    `M ${x + 23.5} ${y + 3} L ${x + 25.5} ${y + 5} V ${y + 20} L ${x + 23} ${y + 22.5} L ${x + 20.5} ${y + 19.5} V ${y + 6} Z`,
    `M ${x + 23} ${y + 24.5} L ${x + 25.5} ${y + 27} V ${y + 42} L ${x + 23.5} ${y + 44} L ${x + 20.5} ${y + 41} V ${y + 27.5} Z`,
    `M ${x + 4} ${y + 47} H ${x + 21} L ${x + 23} ${y + 45} L ${x + 20} ${y + 42} H ${x + 5} L ${x + 2} ${y + 45} Z`,
    `M ${x + 1.5} ${y + 24.5} L ${x + 4.5} ${y + 27.5} V ${y + 41} L ${x + 1.5} ${y + 44} L ${x - 0.5} ${y + 42} V ${y + 27} Z`,
    `M ${x + 1.5} ${y + 3} L ${x + 4.5} ${y + 6} V ${y + 19.5} L ${x + 1.5} ${y + 22.5} L ${x - 0.5} ${y + 20} V ${y + 5} Z`,
    `M ${x + 4.5} ${y + 21} H ${x + 20.5} L ${x + 22.5} ${y + 23.5} L ${x + 20.5} ${y + 26} H ${x + 4.5} L ${x + 2.5} ${y + 23.5} Z`,
  ];

  return (
    <g>
      {segPaths.map((d, i) => (
        <path
          key={i}
          d={d}
          fill={active[i] ? onColor : offColor}
          style={
            active[i]
              ? { filter: 'drop-shadow(0 0 4px rgba(244, 207, 109, 0.78))' }
              : undefined
          }
        />
      ))}
    </g>
  );
}

/**
 * Tactile brushed-gold Makkah-style finger tally ring counter supporting
 * emerald, obsidian, and ivory finishes inside the full HIDAYA main interface.
 */
export const MechanicalCounter: React.FC<MechanicalCounterProps> = ({
  count,
  target,
  completedCycles,
  numeralStyle = 'western',
  finish = 'emerald',
  onSelectFinish,
  onIncrement,
  onRequestReset,
  tapKey,
}) => {
  const [pressed, setPressed] = useState(false);
  const [locked, setLocked] = useState(false);
  const palette = FINISH_PALETTES[finish] ?? FINISH_PALETTES.emerald;

  const displayDigits = useMemo(() => {
    const raw = String(Math.min(9999, Math.max(0, count)));
    return [
      raw.length >= 4 ? raw[raw.length - 4] : null,
      raw.length >= 3 ? raw[raw.length - 3] : null,
      raw.length >= 2 ? raw[raw.length - 2] : null,
      raw[raw.length - 1] ?? '0',
    ];
  }, [count]);

  const handlePress = () => {
    if (locked) return;
    setPressed(true);
    onIncrement();
    window.setTimeout(() => setPressed(false), 90);
  };

  return (
    <div className="w-full flex flex-col items-center gap-2 select-none">
      <div
        role="button"
        tabIndex={0}
        aria-label="خاتم التسبيح الميكانيكي — اضغط للعد"
        onClick={handlePress}
        onKeyDown={(e) => {
          if (e.key === 'Enter') handlePress();
        }}
        className="w-full max-w-[265px] sm:max-w-[290px] flex flex-col items-center cursor-pointer focus:outline-none focus-visible:ring-2 focus-visible:ring-[#D4AF37] rounded-3xl"
      >
        <svg
          viewBox="0 0 320 390"
          className="w-full h-auto drop-shadow-[0_22px_36px_rgba(0,0,0,0.46)] overflow-visible"
          aria-hidden="true"
        >
          <defs>
            <linearGradient id={`mc-body-${finish}`} x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor={palette.bodyTop} />
              <stop offset="35%" stopColor={palette.bodyMid} />
              <stop offset="78%" stopColor={palette.bodyLow} />
              <stop offset="100%" stopColor={palette.bodyBase} />
            </linearGradient>

            <radialGradient id={`mc-sheen-${finish}`} cx="40%" cy="16%" r="65%">
              <stop offset="0%" stopColor={palette.sheen} />
              <stop offset="100%" stopColor="rgba(0,0,0,0)" />
            </radialGradient>

            <linearGradient id="mc-lcd-bg" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#040B08" />
              <stop offset="55%" stopColor="#091511" />
              <stop offset="100%" stopColor="#0E2019" />
            </linearGradient>

            <linearGradient id="mc-gold-rim" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#FCE7A2" />
              <stop offset="38%" stopColor="#D4AF37" />
              <stop offset="72%" stopColor="#B88E2A" />
              <stop offset="100%" stopColor="#7C5C14" />
            </linearGradient>

            <radialGradient id="mc-btn-gold" cx="34%" cy="26%" r="72%">
              <stop offset="0%" stopColor="#FFF0BC" />
              <stop offset="32%" stopColor="#E5C160" />
              <stop offset="74%" stopColor="#B9902C" />
              <stop offset="100%" stopColor="#735512" />
            </radialGradient>

            <linearGradient id={`mc-strap-${finish}`} x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor={palette.strapTop} />
              <stop offset="50%" stopColor={palette.strapMid} />
              <stop offset="100%" stopColor={palette.strapLow} />
            </linearGradient>
          </defs>

          {/* Curved Silicone Finger Strap */}
          <g>
            <path
              d="M 102 288 C 82 328, 92 374, 160 374 C 228 374, 238 328, 218 288 L 194 288 C 206 320, 200 348, 160 348 C 120 348, 114 320, 126 288 Z"
              fill={`url(#mc-strap-${finish})`}
              stroke={palette.strapStroke}
              strokeWidth="1.5"
            />
            {[116, 138, 160, 182, 204].map((hx, idx) => (
              <ellipse
                key={idx}
                cx={hx}
                cy={358 - Math.abs(idx - 2) * 3}
                rx="4.2"
                ry="3.6"
                fill="#040C09"
                stroke="rgba(212,175,55,0.22)"
                strokeWidth="0.6"
              />
            ))}
          </g>

          {/* Sculpted Metallic Ring Housing */}
          <path
            d="M 60 72 C 60 28, 102 14, 160 14 C 218 14, 260 28, 260 72 C 260 112, 245 142, 247 188 C 250 245, 224 300, 160 300 C 96 300, 70 245, 73 188 C 75 142, 60 112, 60 72 Z"
            fill={`url(#mc-body-${finish})`}
            stroke={palette.bodyStroke}
            strokeWidth="2"
          />
          <path
            d="M 60 72 C 60 28, 102 14, 160 14 C 218 14, 260 28, 260 72 C 260 112, 245 142, 247 188 C 250 245, 224 300, 160 300 C 96 300, 70 245, 73 188 C 75 142, 60 112, 60 72 Z"
            fill={`url(#mc-sheen-${finish})`}
          />

          {/* Side Arabesque Gold Filigree */}
          <g stroke="#D4AF37" strokeOpacity="0.7" strokeWidth="1.2" fill="none">
            <path d="M 88 146 C 95 170, 96 206, 91 236 C 99 216, 102 178, 92 146 Z" />
            <circle cx="94" cy="176" r="2.2" fill="#D4AF37" />
            <circle cx="96" cy="200" r="2.2" fill="#D4AF37" />
            <path d="M 232 146 C 225 170, 224 206, 229 236 C 221 216, 218 178, 228 146 Z" />
            <circle cx="226" cy="176" r="2.2" fill="#D4AF37" />
            <circle cx="224" cy="200" r="2.2" fill="#D4AF37" />
          </g>

          {/* Glossy Inner Upper Visor */}
          <rect
            x="78"
            y="38"
            width="164"
            height="88"
            rx="24"
            fill="#060D0A"
            stroke="rgba(212,175,55,0.28)"
            strokeWidth="1.1"
          />

          {/* Flanking Ornamental Motifs */}
          <g stroke="#D4AF37" strokeOpacity="0.58" strokeWidth="1" fill="none">
            <path d="M 90 66 L 94 74 L 90 82 L 86 74 Z M 90 82 V 98 M 90 50 V 66" />
            <path d="M 230 66 L 234 74 L 230 82 L 226 74 Z M 230 82 V 98 M 230 50 V 66" />
          </g>

          {/* Recessed Gold-Bezel LCD Window */}
          <rect
            x="98"
            y="48"
            width="124"
            height="68"
            rx="12"
            fill="url(#mc-lcd-bg)"
            stroke="url(#mc-gold-rim)"
            strokeWidth="3"
          />

          {/* Diagonal Specular Glass Reflection */}
          <path
            d="M 103 53 H 217 C 217 65, 160 74, 103 62 Z"
            fill="rgba(255,255,255,0.08)"
          />

          {/* 4 Glowing 7-segment LCD digits (strictly LTR) */}
          <g key={tapKey} className="animate-bead-pulse">
            <SevenSegmentDigit digit={displayDigits[0]} x={108} y={59} />
            <SevenSegmentDigit digit={displayDigits[1]} x={135} y={59} />
            <SevenSegmentDigit digit={displayDigits[2]} x={162} y={59} />
            <SevenSegmentDigit digit={displayDigits[3]} x={189} y={59} />
          </g>

          {/* Side Gold Reset Button */}
          <g
            role="button"
            tabIndex={0}
            aria-label="زر التصفير الجانبي"
            onClick={(e) => {
              e.stopPropagation();
              onRequestReset();
            }}
            className="cursor-pointer"
          >
            <rect
              x="247"
              y="148"
              width="15"
              height="26"
              rx="6"
              fill="url(#mc-gold-rim)"
              stroke="#5A420D"
              strokeWidth="1"
            />
            <circle cx="254.5" cy="161" r="4.5" fill="none" stroke="#4D370A" strokeWidth="1" />
          </g>

          {/* Side Gold Lock Button */}
          <g
            role="button"
            tabIndex={0}
            aria-label={locked ? 'إلغاء قفل العداد' : 'قفل العداد'}
            onClick={(e) => {
              e.stopPropagation();
              setLocked((prev) => !prev);
            }}
            className="cursor-pointer"
          >
            <rect
              x="247"
              y="188"
              width="13"
              height="18"
              rx="5"
              fill={locked ? '#F4DA8D' : 'url(#mc-gold-rim)'}
              stroke="#5A420D"
              strokeWidth="1"
            />
          </g>

          {/* Recessed Main Button Socket */}
          <circle
            cx="160"
            cy="214"
            r="61"
            fill={palette.socketFill}
            stroke={palette.socketStroke}
            strokeWidth="2.2"
          />

          {/* Main Raised Brushed-Gold Mechanical Click Button */}
          <g
            style={{
              transform: pressed ? 'translateY(3px) scale(0.962)' : 'translateY(0px) scale(1)',
              transformOrigin: '160px 214px',
              transition: 'transform 85ms cubic-bezier(0.2, 0.8, 0.2, 1)',
            }}
          >
            <circle
              cx="160"
              cy="214"
              r="52"
              fill="url(#mc-btn-gold)"
              stroke="#5D440E"
              strokeWidth="1.8"
            />
            <circle
              cx="160"
              cy="214"
              r="45"
              fill="none"
              stroke="rgba(124, 92, 20, 0.48)"
              strokeWidth="1.2"
            />
            <circle
              cx="160"
              cy="214"
              r="37"
              fill="none"
              stroke="rgba(255, 248, 224, 0.45)"
              strokeWidth="1.1"
            />
            <ellipse
              cx="148"
              cy="192"
              rx="22"
              ry="10"
              fill="rgba(255,255,255,0.2)"
              transform="rotate(-18 148 192)"
            />
          </g>
        </svg>
      </div>

      {/* Subtle LTR readout, lock toggle & finish swatches */}
      <div className="flex flex-wrap items-center justify-center gap-2.5 text-xs text-[#56635E] dark:text-[#A5B8B0]">
        <span dir="ltr" className="font-mono-tabular font-semibold text-[#0F3F33] dark:text-[#F4D98C]">
          {formatDigits(count, numeralStyle)} / {formatDigits(target, numeralStyle)}
        </span>
        <span>·</span>
        <span>الدورات: {formatDigits(completedCycles, numeralStyle)}</span>
        <span>·</span>
        <button
          type="button"
          onClick={() => setLocked((prev) => !prev)}
          className="inline-flex items-center gap-1 font-medium text-[#8C6C2D] dark:text-[#E8C87A] cursor-pointer"
        >
          {locked ? <Lock className="w-3.5 h-3.5" /> : <Unlock className="w-3.5 h-3.5" />}
          <span>{locked ? 'مقفول' : 'قفل'}</span>
        </button>
        {onSelectFinish && (
          <>
            <span>·</span>
            <span className="inline-flex items-center gap-1.5" role="group" aria-label="لون طلاء الخاتم">
              {(['emerald', 'obsidian', 'ivory'] as RingFinish[]).map((f) => {
                const active = finish === f;
                return (
                  <button
                    key={f}
                    type="button"
                    title={FINISH_PALETTES[f].label}
                    aria-label={FINISH_PALETTES[f].label}
                    onClick={() => onSelectFinish(f)}
                    className={`w-4 h-4 rounded-full border transition-transform cursor-pointer ${
                      active
                        ? 'scale-125 border-[#D4AF37] ring-1 ring-[#D4AF37]'
                        : 'border-black/25 opacity-75 hover:opacity-100'
                    }`}
                    style={{ backgroundColor: FINISH_PALETTES[f].swatch }}
                  />
                );
              })}
            </span>
          </>
        )}
      </div>
    </div>
  );
};
