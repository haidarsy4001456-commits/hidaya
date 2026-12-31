import type { NumeralStyle } from '../types/hidaya';

const ARABIC_INDIC_DIGITS = ['٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'];

/**
 * Formats numbers according to the user's selected numeral display preference:
 * - 'hindi' (UI label: "الأرقام العربية (١٢٣)") -> Eastern Arabic / Arabic-Indic digits (٠-٩)
 * - 'western' (UI label: "الأرقام الإنجليزية (123)") -> Western / Latin digits (0-9)
 * Storage keys remain unchanged for backwards compatibility with saved preferences and backups.
 */
export function formatDigits(
  value: number | string,
  style: NumeralStyle = 'western'
): string {
  const str = String(value);
  if (style === 'hindi') {
    return str.replace(/[0-9]/g, (d) => ARABIC_INDIC_DIGITS[Number(d)] ?? d);
  }
  return str.replace(/[٠-٩]/g, (d) => String(ARABIC_INDIC_DIGITS.indexOf(d)));
}

