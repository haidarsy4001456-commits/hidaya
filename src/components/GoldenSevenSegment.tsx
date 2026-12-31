import React, { useMemo } from 'react';
import type { NumeralStyle } from '../types/hidaya';
import { formatDigits } from '../services/numerals';

interface GoldenSevenSegmentProps {
  value: number;
  numeralStyle: NumeralStyle;
  digits?: number;
  className?: string;
}

// Segment order: a (top), b (top-right), c (bottom-right), d (bottom), e (bottom-left), f (top-left), g (middle)
const DIGIT_MAP: Record<string, [number, number, number, number, number, number, number]> = {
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

const SEGMENT_POLYGONS: string[] = [
  '8,2 30,2 26,7 12,7',       // a (top)
  '31,4 35,8 33,27 29,29 27,26 28,9', // b (top-right)
  '29,33 33,36 31,55 27,59 25,54 26,37', // c (bottom-right)
  '10,56 26,56 29,61 6,61',   // d (bottom)
  '4,36 8,33 10,37 9,54 5,59 2,55', // e (bottom-left)
  '6,8 10,4 11,9 10,26 6,29 4,27',  // f (top-left)
  '9,29 27,29 30,31 27,34 9,34 6,31', // g (middle)
];

/**
 * Lightweight, GPU-friendly Golden 7-Segment LED counter display.
 * Uses authentic chamfered SVG LED polygons for Western digits and crisp
 * glowing Hindi numerals with subtle dimmed backing for Hindi numeral mode.
 * Zero SVG blur filters for locked 60–120fps rapid tapping.
 */
export const GoldenSevenSegment: React.FC<GoldenSevenSegmentProps> = ({
  value,
  numeralStyle,
  digits = 3,
  className = '',
}) => {
  const safeVal = Math.max(0, Math.floor(value));
  const padded = useMemo(() => {
    const str = String(safeVal);
    return str.length >= digits ? str.slice(-digits) : str.padStart(digits, '0');
  }, [safeVal, digits]);

  if (numeralStyle === 'hindi') {
    const ghost = '٨'.repeat(Math.max(digits, padded.length));
    const display = formatDigits(padded, 'hindi');
    return (
      <div
        dir="ltr"
        aria-live="polite"
        className={`relative inline-flex items-center justify-center font-mono-tabular select-none ${className}`}
      >
        <span
          aria-hidden="true"
          className="text-[32px] sm:text-[36px] font-bold tracking-[0.14em] leading-none text-[#D4AF37]/14"
        >
          {ghost}
        </span>
        <span className="absolute inset-0 flex items-center justify-center text-[32px] sm:text-[36px] font-bold tracking-[0.14em] leading-none text-[#F7E093] drop-shadow-[0_0_8px_rgba(232,194,76,0.55)]">
          {display}
        </span>
      </div>
    );
  }

  const chars = padded.split('');
  const firstNonZero = chars.findIndex((ch) => ch !== '0');

  return (
    <div
      dir="ltr"
      aria-label={String(safeVal)}
      aria-live="polite"
      className={`inline-flex items-center justify-center gap-1.5 sm:gap-2 select-none ${className}`}
    >
      {chars.map((ch, idx) => {
        const mask = DIGIT_MAP[ch] ?? DIGIT_MAP['0'];
        // Subtle dim on leading zero segments to mirror authentic digital LCD elegance
        const isLeadingZero = firstNonZero === -1 ? idx < chars.length - 1 : idx < firstNonZero;
        return (
          <svg
            key={idx}
            viewBox="0 0 38 64"
            className="w-[30px] h-[50px] sm:w-[34px] sm:h-[56px]"
            aria-hidden="true"
          >
            {SEGMENT_POLYGONS.map((points, sIdx) => {
              const on = mask[sIdx] === 1;
              const fill = on
                ? isLeadingZero
                  ? 'rgba(212, 175, 55, 0.24)'
                  : '#F6DE8D'
                : 'rgba(212, 175, 55, 0.08)';
              return (
                <polygon
                  key={sIdx}
                  points={points}
                  fill={fill}
                />
              );
            })}
          </svg>
        );
      })}
    </div>
  );
};
