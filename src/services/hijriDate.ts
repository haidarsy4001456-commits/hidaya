/**
 * Offline Hijri + Gregorian Arabic date formatter using native Intl calendars
 * (zero network or API dependencies).
 */
export interface OfflineDateParts {
  weekday: string;
  hijri: string;
  gregorian: string;
}

export function formatOfflineDateParts(date: Date = new Date()): OfflineDateParts {
  const weekday = new Intl.DateTimeFormat('ar-SA', { weekday: 'long' }).format(date);

  let hijri = '';
  try {
    const hFmt = new Intl.DateTimeFormat('ar-SA-u-ca-islamic-umalqura-nu-latn', {
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    });
    hijri = hFmt.format(date).replace(/هـ/g, '').trim() + ' هـ';
  } catch {
    try {
      const hFallback = new Intl.DateTimeFormat('ar-u-ca-islamic-nu-latn', {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      });
      hijri = hFallback.format(date).replace(/هـ/g, '').trim() + ' هـ';
    } catch {
      hijri = '';
    }
  }

  let gregorian = '';
  try {
    const gFmt = new Intl.DateTimeFormat('ar-EG-u-nu-latn', {
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    });
    gregorian = gFmt.format(date) + ' م';
  } catch {
    gregorian = `${date.getDate()}/${date.getMonth() + 1}/${date.getFullYear()} م`;
  }

  return { weekday, hijri, gregorian };
}

export function formatOfflineHijriGregorian(date: Date = new Date()): string {
  const { weekday, hijri, gregorian } = formatOfflineDateParts(date);
  return hijri ? `${weekday}: ${hijri} | ${gregorian}` : `${weekday}: ${gregorian}`;
}
