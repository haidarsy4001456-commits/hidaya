/**
 * Online Prayer Times sync via the free public AlAdhan API (zero API keys),
 * with strict HH:mm validation and persistent local cache for seamless offline fallback.
 */

import type { IslamicCity, PrayerCalcMethodId } from '../data/islamicCities';
import {
  calculateQiblaBearing,
  formatMinutesTo12Ar,
  formatMinutesTo24,
  type DailyPrayerTimes,
  type PrayerKey,
  type PrayerScheduleItem,
} from './prayerEngine';

export const ALADHAN_METHOD_IDS: Record<PrayerCalcMethodId, number> = {
  umm_al_qura: 4,
  egyptian: 5,
  mwl: 3,
  karachi: 1,
  diyanet: 13,
  gulf: 8,
};

export interface CachedOnlineTimings {
  cacheKey: string;
  dateKey: string;
  cityId: string;
  lat: number;
  lng: number;
  locationLabelAr: string;
  methodId: PrayerCalcMethodId;
  asrHanafi: boolean;
  sunriseMinutes: number;
  prayersMinutes: Record<PrayerKey, number>;
  fetchedAt: number;
  sourceLabel: string;
}

const STORAGE_KEY = 'hidaya_online_prayer_cache_v1';
const HHMM_REGEX = /^(\d{1,2}):(\d{2})/;

export function parseTimeStringToMinutes(raw?: string | null): number | null {
  if (!raw || typeof raw !== 'string') return null;
  const match = raw.trim().match(HHMM_REGEX);
  if (!match) return null;
  const hh = Number(match[1]);
  const mm = Number(match[2]);
  if (!Number.isInteger(hh) || !Number.isInteger(mm)) return null;
  if (hh < 0 || hh > 23 || mm < 0 || mm > 59) return null;
  return hh * 60 + mm;
}

export function buildPrayerCacheKey(
  dateKey: string,
  lat: number,
  lng: number,
  methodId: PrayerCalcMethodId,
  asrHanafi: boolean
): string {
  return `${dateKey}_${lat.toFixed(3)}_${lng.toFixed(3)}_${methodId}_${asrHanafi ? 1 : 0}`;
}

export function parseAlAdhanResponse(
  json: unknown,
  meta: {
    dateKey: string;
    cityId: string;
    lat: number;
    lng: number;
    locationLabelAr: string;
    methodId: PrayerCalcMethodId;
    asrHanafi: boolean;
  }
): CachedOnlineTimings | null {
  if (!json || typeof json !== 'object') return null;
  const root = json as { data?: { timings?: Record<string, string>; meta?: { timezone?: string } } };
  const timings = root.data?.timings;
  if (!timings || typeof timings !== 'object') return null;

  const fajr = parseTimeStringToMinutes(timings.Fajr);
  const sunrise = parseTimeStringToMinutes(timings.Sunrise);
  const dhuhr = parseTimeStringToMinutes(timings.Dhuhr);
  const asr = parseTimeStringToMinutes(timings.Asr);
  const maghrib = parseTimeStringToMinutes(timings.Maghrib);
  const isha = parseTimeStringToMinutes(timings.Isha);

  if (
    fajr == null ||
    sunrise == null ||
    dhuhr == null ||
    asr == null ||
    maghrib == null ||
    isha == null
  ) {
    return null;
  }

  // Chronological sanity check
  if (!(fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha)) {
    return null;
  }

  return {
    cacheKey: buildPrayerCacheKey(meta.dateKey, meta.lat, meta.lng, meta.methodId, meta.asrHanafi),
    dateKey: meta.dateKey,
    cityId: meta.cityId,
    lat: meta.lat,
    lng: meta.lng,
    locationLabelAr: meta.locationLabelAr,
    methodId: meta.methodId,
    asrHanafi: meta.asrHanafi,
    sunriseMinutes: sunrise,
    prayersMinutes: { fajr, dhuhr, asr, maghrib, isha },
    fetchedAt: Date.now(),
    sourceLabel: root.data?.meta?.timezone ? `AlAdhan (${root.data.meta.timezone})` : 'AlAdhan',
  };
}

export function applyCachedTimingsToDaily(
  baseDaily: DailyPrayerTimes,
  cached: CachedOnlineTimings | null,
  expectedCacheKey: string
): { daily: DailyPrayerTimes; isUsingOnline: boolean; syncedAt?: number } {
  if (!cached || cached.cacheKey !== expectedCacheKey) {
    return { daily: baseDaily, isUsingOnline: false };
  }

  const defs: Array<{ key: PrayerKey; labelAr: string }> = [
    { key: 'fajr', labelAr: 'الفجر' },
    { key: 'dhuhr', labelAr: 'الظهر' },
    { key: 'asr', labelAr: 'العصر' },
    { key: 'maghrib', labelAr: 'المغرب' },
    { key: 'isha', labelAr: 'العشاء' },
  ];

  const prayers: PrayerScheduleItem[] = defs.map((d) => {
    const min = cached.prayersMinutes[d.key];
    return {
      key: d.key,
      labelAr: d.labelAr,
      minutesSinceMidnight: min,
      time24: formatMinutesTo24(min),
      time12Ar: formatMinutesTo12Ar(min),
    };
  });

  const cityOverride: IslamicCity = {
    ...baseDaily.city,
    lat: cached.lat,
    lng: cached.lng,
    nameAr: cached.locationLabelAr || baseDaily.city.nameAr,
  };

  return {
    daily: {
      city: cityOverride,
      dateKey: cached.dateKey,
      sunriseMinutes: cached.sunriseMinutes,
      prayers,
      qiblaBearingDeg: calculateQiblaBearing(cached.lat, cached.lng),
    },
    isUsingOnline: true,
    syncedAt: cached.fetchedAt,
  };
}

export function loadCachedOnlineTimings(expectedCacheKey: string): CachedOnlineTimings | null {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Record<string, CachedOnlineTimings>;
    const entry = parsed?.[expectedCacheKey];
    return entry && entry.cacheKey === expectedCacheKey ? entry : null;
  } catch {
    return null;
  }
}

export function saveCachedOnlineTimings(entry: CachedOnlineTimings): void {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    const parsed = raw ? (JSON.parse(raw) as Record<string, CachedOnlineTimings>) : {};
    // Keep cache compact (max 12 most recent entries)
    const entries = Object.values(parsed)
      .filter((item) => item && item.cacheKey && item.cacheKey !== entry.cacheKey)
      .sort((a, b) => (b.fetchedAt ?? 0) - (a.fetchedAt ?? 0))
      .slice(0, 11);
    const next: Record<string, CachedOnlineTimings> = { [entry.cacheKey]: entry };
    for (const item of entries) {
      next[item.cacheKey] = item;
    }
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
  } catch {
    // Storage quota or private mode; ignore silently
  }
}

export async function fetchOnlinePrayerTimes(params: {
  city: IslamicCity;
  date: Date;
  asrHanafi: boolean;
  latOverride?: number | null;
  lngOverride?: number | null;
  locationLabelOverride?: string | null;
  timeoutMs?: number;
}): Promise<CachedOnlineTimings | null> {
  const { city, date, asrHanafi, timeoutMs = 8000 } = params;
  const lat = typeof params.latOverride === 'number' ? params.latOverride : city.lat;
  const lng = typeof params.lngOverride === 'number' ? params.lngOverride : city.lng;
  const label = params.locationLabelOverride || city.nameAr;
  const year = date.getFullYear();
  const month = date.getMonth() + 1;
  const day = date.getDate();
  const dateKey = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
  const ddmmyyyy = `${String(day).padStart(2, '0')}-${String(month).padStart(2, '0')}-${year}`;
  const methodNum = ALADHAN_METHOD_IDS[city.method] ?? 3;
  const school = asrHanafi ? 1 : 0;

  const url = `https://api.aladhan.com/v1/timings/${ddmmyyyy}?latitude=${lat}&longitude=${lng}&method=${methodNum}&school=${school}`;

  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) return null;
    const json: unknown = await res.json();
    const parsed = parseAlAdhanResponse(json, {
      dateKey,
      cityId: city.id,
      lat,
      lng,
      locationLabelAr: label,
      methodId: city.method,
      asrHanafi,
    });
    if (parsed) {
      saveCachedOnlineTimings(parsed);
    }
    return parsed;
  } catch {
    return null;
  } finally {
    window.clearTimeout(timer);
  }
}

export function requestCurrentCoordinates(timeoutMs = 8000): Promise<{ lat: number; lng: number } | null> {
  return new Promise((resolve) => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      resolve(null);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => resolve({ lat: pos.coords.latitude, lng: pos.coords.longitude }),
      () => resolve(null),
      { enableHighAccuracy: false, timeout: timeoutMs, maximumAge: 600_000 }
    );
  });
}
