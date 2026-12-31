/**
 * 100% offline astronomical prayer times & great-circle Qibla engine.
 * Based on standard solar declination / equation-of-time equations
 * (no network calls, no API keys, ±1 min accuracy across the Arab & Islamic world).
 */

import {
  PRAYER_CALC_METHODS,
  type IslamicCity,
  type PrayerCalcMethodId,
} from '../data/islamicCities';

export type PrayerKey = 'fajr' | 'dhuhr' | 'asr' | 'maghrib' | 'isha';

export interface PrayerScheduleItem {
  key: PrayerKey;
  labelAr: string;
  minutesSinceMidnight: number;
  time24: string; // HH:mm
  time12Ar: string; // e.g., 3:45 م
}

export interface DailyPrayerTimes {
  city: IslamicCity;
  dateKey: string;
  sunriseMinutes: number;
  prayers: PrayerScheduleItem[];
  qiblaBearingDeg: number; // 0..360 clockwise from True North
}

export interface NextPrayerInfo {
  current: PrayerScheduleItem;
  next: PrayerScheduleItem;
  activeIndex: number; // 0..4 index in prayers array
  remainingSeconds: number;
  remainingFormatted: string; // HH:MM:SS
  isTomorrow: boolean;
}

const KAABA_LAT = 21.422487;
const KAABA_LNG = 39.826206;

const DEG2RAD = Math.PI / 180;
const RAD2DEG = 180 / Math.PI;

function dsin(d: number): number {
  return Math.sin(d * DEG2RAD);
}
function dcos(d: number): number {
  return Math.cos(d * DEG2RAD);
}
function dtan(d: number): number {
  return Math.tan(d * DEG2RAD);
}
function darcsin(x: number): number {
  return Math.asin(Math.max(-1, Math.min(1, x))) * RAD2DEG;
}
function darccos(x: number): number {
  return Math.acos(Math.max(-1, Math.min(1, x))) * RAD2DEG;
}
function darctan2(y: number, x: number): number {
  return Math.atan2(y, x) * RAD2DEG;
}
function darccot(x: number): number {
  return Math.atan(1 / x) * RAD2DEG;
}

function fixAngle(a: number): number {
  return ((a % 360) + 360) % 360;
}
function fixHour(h: number): number {
  return ((h % 24) + 24) % 24;
}

function julianDate(year: number, month: number, day: number): number {
  let y = year;
  let m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  const a = Math.floor(y / 100);
  const b = 2 - a + Math.floor(a / 4);
  return (
    Math.floor(365.25 * (y + 4716)) +
    Math.floor(30.6001 * (m + 1)) +
    day +
    b -
    1524.5
  );
}

function sunPosition(jd: number): { decl: number; eqt: number } {
  const D = jd - 2451545.0;
  const g = fixAngle(357.529 + 0.98560028 * D);
  const q = fixAngle(280.459 + 0.98564736 * D);
  const L = fixAngle(q + 1.915 * dsin(g) + 0.02 * dsin(2 * g));
  const e = 23.439 - 0.00000036 * D;
  const RA = darctan2(dcos(e) * dsin(L), dcos(L)) / 15;
  const eqt = q / 15 - fixHour(RA);
  const decl = darcsin(dsin(e) * dsin(L));
  return { decl, eqt };
}

function hourAngle(lat: number, decl: number, altitudeDeg: number): number {
  const num = dsin(altitudeDeg) - dsin(lat) * dsin(decl);
  const den = dcos(lat) * dcos(decl);
  return darccos(num / den) / 15;
}

function asrHourAngle(lat: number, decl: number, shadowFactor = 1): number {
  const alt = darccot(shadowFactor + dtan(Math.abs(lat - decl)));
  return hourAngle(lat, decl, alt);
}

export function formatMinutesTo24(totalMinutes: number): string {
  const norm = ((Math.round(totalMinutes) % 1440) + 1440) % 1440;
  const hh = Math.floor(norm / 60);
  const mm = norm % 60;
  return `${String(hh).padStart(2, '0')}:${String(mm).padStart(2, '0')}`;
}

export function formatMinutesTo12Ar(totalMinutes: number): string {
  const norm = ((Math.round(totalMinutes) % 1440) + 1440) % 1440;
  const hh24 = Math.floor(norm / 60);
  const mm = norm % 60;
  const period = hh24 >= 12 ? 'م' : 'ص';
  const hh12 = hh24 % 12 === 0 ? 12 : hh24 % 12;
  return `${hh12}:${String(mm).padStart(2, '0')} ${period}`;
}

export function calculateQiblaBearing(lat: number, lng: number): number {
  const dLng = (KAABA_LNG - lng) * DEG2RAD;
  const lat1 = lat * DEG2RAD;
  const lat2 = KAABA_LAT * DEG2RAD;
  const y = Math.sin(dLng);
  const x = Math.cos(lat1) * Math.tan(lat2) - Math.sin(lat1) * Math.cos(dLng);
  return Math.round(fixAngle(Math.atan2(y, x) * RAD2DEG));
}

export function calculateDailyPrayerTimes(
  city: IslamicCity,
  date: Date = new Date(),
  methodOverride?: PrayerCalcMethodId,
  asrHanafi = false
): DailyPrayerTimes {
  const method = PRAYER_CALC_METHODS[methodOverride ?? city.method];
  const year = date.getFullYear();
  const month = date.getMonth() + 1;
  const day = date.getDate();

  const jd = julianDate(year, month, day) - city.lng / (15 * 24);
  const { decl, eqt } = sunPosition(jd + 0.5);

  const dhuhrH = fixHour(12 + city.utcOffsetHours - city.lng / 15 - eqt);
  const sunriseH = dhuhrH - hourAngle(city.lat, decl, -0.833);
  const sunsetH = dhuhrH + hourAngle(city.lat, decl, -0.833);
  const fajrH = dhuhrH - hourAngle(city.lat, decl, -method.fajrAngle);
  const asrH = dhuhrH + asrHourAngle(city.lat, decl, asrHanafi ? 2 : 1);
  const ishaH =
    method.ishaIntervalMinutes != null
      ? sunsetH + method.ishaIntervalMinutes / 60
      : dhuhrH + hourAngle(city.lat, decl, -(method.ishaAngle ?? 17));

  const toMin = (h: number) => Math.round(fixHour(h) * 60);

  const raw: Array<{ key: PrayerKey; labelAr: string; min: number }> = [
    { key: 'fajr', labelAr: 'الفجر', min: toMin(fajrH) },
    { key: 'dhuhr', labelAr: 'الظهر', min: toMin(dhuhrH) },
    { key: 'asr', labelAr: 'العصر', min: toMin(asrH) },
    { key: 'maghrib', labelAr: 'المغرب', min: toMin(sunsetH) },
    { key: 'isha', labelAr: 'العشاء', min: toMin(ishaH) },
  ];

  const prayers: PrayerScheduleItem[] = raw.map((item) => ({
    key: item.key,
    labelAr: item.labelAr,
    minutesSinceMidnight: item.min,
    time24: formatMinutesTo24(item.min),
    time12Ar: formatMinutesTo12Ar(item.min),
  }));

  const dateKey = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;

  return {
    city,
    dateKey,
    sunriseMinutes: toMin(sunriseH),
    prayers,
    qiblaBearingDeg: calculateQiblaBearing(city.lat, city.lng),
  };
}

export function computeNextPrayer(
  daily: DailyPrayerTimes,
  now: Date = new Date()
): NextPrayerInfo {
  const nowSeconds = now.getHours() * 3600 + now.getMinutes() * 60 + now.getSeconds();
  let nextIdx = daily.prayers.findIndex((p) => p.minutesSinceMidnight * 60 > nowSeconds);
  let isTomorrow = false;

  if (nextIdx === -1) {
    nextIdx = 0;
    isTomorrow = true;
  }

  const next = daily.prayers[nextIdx];
  const currentIdx = (nextIdx + daily.prayers.length - 1) % daily.prayers.length;
  const current = daily.prayers[currentIdx];

  const targetSeconds = next.minutesSinceMidnight * 60 + (isTomorrow ? 86400 : 0);
  const remainingSeconds = Math.max(0, targetSeconds - nowSeconds);

  const hh = Math.floor(remainingSeconds / 3600);
  const mm = Math.floor((remainingSeconds % 3600) / 60);
  const ss = remainingSeconds % 60;
  const remainingFormatted = `${String(hh).padStart(2, '0')}:${String(mm).padStart(2, '0')}:${String(ss).padStart(2, '0')}`;

  return {
    current,
    next,
    activeIndex: nextIdx,
    remainingSeconds,
    remainingFormatted,
    isTomorrow,
  };
}
