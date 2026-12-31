/**
 * Curated 100% offline catalog of major Arab & Islamic world cities
 * with accurate WGS84 coordinates, standard UTC offsets, and default
 * regional prayer calculation methods.
 */

export type PrayerCalcMethodId =
  | 'umm_al_qura'
  | 'egyptian'
  | 'mwl'
  | 'karachi'
  | 'diyanet'
  | 'gulf';

export interface PrayerCalcMethod {
  id: PrayerCalcMethodId;
  labelAr: string;
  fajrAngle: number;
  ishaAngle?: number;
  ishaIntervalMinutes?: number;
}

export const PRAYER_CALC_METHODS: Record<PrayerCalcMethodId, PrayerCalcMethod> = {
  umm_al_qura: {
    id: 'umm_al_qura',
    labelAr: 'أم القرى (السعودية)',
    fajrAngle: 18.5,
    ishaIntervalMinutes: 90,
  },
  egyptian: {
    id: 'egyptian',
    labelAr: 'الهيئة المصرية العامة للمساحة',
    fajrAngle: 19.5,
    ishaAngle: 17.5,
  },
  mwl: {
    id: 'mwl',
    labelAr: 'رابطة العالم الإسلامي',
    fajrAngle: 18,
    ishaAngle: 17,
  },
  karachi: {
    id: 'karachi',
    labelAr: 'جامعة العلوم الإسلامية (كراتشي)',
    fajrAngle: 18,
    ishaAngle: 18,
  },
  diyanet: {
    id: 'diyanet',
    labelAr: 'رئاسة الشؤون الدينية (تركيا)',
    fajrAngle: 18,
    ishaAngle: 17,
  },
  gulf: {
    id: 'gulf',
    labelAr: 'توقيت الخليج العربي',
    fajrAngle: 19.5,
    ishaIntervalMinutes: 90,
  },
};

export interface IslamicCity {
  id: string;
  nameAr: string;
  countryAr: string;
  lat: number;
  lng: number;
  utcOffsetHours: number;
  method: PrayerCalcMethodId;
}

export const ISLAMIC_CITIES: IslamicCity[] = [
  // Arabian Peninsula & Gulf
  { id: 'makkah', nameAr: 'مكة المكرمة', countryAr: 'السعودية', lat: 21.4225, lng: 39.8262, utcOffsetHours: 3, method: 'umm_al_qura' },
  { id: 'madinah', nameAr: 'المدينة المنورة', countryAr: 'السعودية', lat: 24.4672, lng: 39.6112, utcOffsetHours: 3, method: 'umm_al_qura' },
  { id: 'riyadh', nameAr: 'الرياض', countryAr: 'السعودية', lat: 24.7136, lng: 46.6753, utcOffsetHours: 3, method: 'umm_al_qura' },
  { id: 'jeddah', nameAr: 'جدة', countryAr: 'السعودية', lat: 21.4858, lng: 39.1925, utcOffsetHours: 3, method: 'umm_al_qura' },
  { id: 'dammam', nameAr: 'الدمام', countryAr: 'السعودية', lat: 26.4207, lng: 50.0888, utcOffsetHours: 3, method: 'umm_al_qura' },
  { id: 'dubai', nameAr: 'دبي', countryAr: 'الإمارات', lat: 25.2048, lng: 55.2708, utcOffsetHours: 4, method: 'gulf' },
  { id: 'abudhabi', nameAr: 'أبوظبي', countryAr: 'الإمارات', lat: 24.4539, lng: 54.3773, utcOffsetHours: 4, method: 'gulf' },
  { id: 'doha', nameAr: 'الدوحة', countryAr: 'قطر', lat: 25.2854, lng: 51.531, utcOffsetHours: 3, method: 'gulf' },
  { id: 'kuwait', nameAr: 'الكويت', countryAr: 'الكويت', lat: 29.3759, lng: 47.9774, utcOffsetHours: 3, method: 'gulf' },
  { id: 'manama', nameAr: 'المنامة', countryAr: 'البحرين', lat: 26.2285, lng: 50.586, utcOffsetHours: 3, method: 'gulf' },
  { id: 'muscat', nameAr: 'مسقط', countryAr: 'عُمان', lat: 23.588, lng: 58.3829, utcOffsetHours: 4, method: 'gulf' },
  { id: 'sanaa', nameAr: 'صنعاء', countryAr: 'اليمن', lat: 15.3694, lng: 44.191, utcOffsetHours: 3, method: 'umm_al_qura' },
  { id: 'aden', nameAr: 'عدن', countryAr: 'اليمن', lat: 12.7855, lng: 45.0187, utcOffsetHours: 3, method: 'umm_al_qura' },
  // Levant & Iraq
  { id: 'damascus', nameAr: 'دمشق', countryAr: 'سوريا', lat: 33.5138, lng: 36.2765, utcOffsetHours: 3, method: 'mwl' },
  { id: 'aleppo', nameAr: 'حلب', countryAr: 'سوريا', lat: 36.2021, lng: 37.1343, utcOffsetHours: 3, method: 'mwl' },
  { id: 'homs', nameAr: 'حمص', countryAr: 'سوريا', lat: 34.7324, lng: 36.7137, utcOffsetHours: 3, method: 'mwl' },
  { id: 'jerusalem', nameAr: 'القدس', countryAr: 'فلسطين', lat: 31.7683, lng: 35.2137, utcOffsetHours: 2, method: 'egyptian' },
  { id: 'gaza', nameAr: 'غزة', countryAr: 'فلسطين', lat: 31.5017, lng: 34.4668, utcOffsetHours: 2, method: 'egyptian' },
  { id: 'amman', nameAr: 'عمّان', countryAr: 'الأردن', lat: 31.9454, lng: 35.9284, utcOffsetHours: 3, method: 'mwl' },
  { id: 'beirut', nameAr: 'بيروت', countryAr: 'لبنان', lat: 33.8938, lng: 35.5018, utcOffsetHours: 2, method: 'mwl' },
  { id: 'baghdad', nameAr: 'بغداد', countryAr: 'العراق', lat: 33.3152, lng: 44.3661, utcOffsetHours: 3, method: 'mwl' },
  { id: 'basra', nameAr: 'البصرة', countryAr: 'العراق', lat: 30.5085, lng: 47.7804, utcOffsetHours: 3, method: 'mwl' },
  { id: 'erbil', nameAr: 'أربيل', countryAr: 'العراق', lat: 36.1911, lng: 44.0092, utcOffsetHours: 3, method: 'mwl' },
  // Nile Valley & North Africa
  { id: 'cairo', nameAr: 'القاهرة', countryAr: 'مصر', lat: 30.0444, lng: 31.2357, utcOffsetHours: 2, method: 'egyptian' },
  { id: 'alexandria', nameAr: 'الإسكندرية', countryAr: 'مصر', lat: 31.2001, lng: 29.9187, utcOffsetHours: 2, method: 'egyptian' },
  { id: 'khartoum', nameAr: 'الخرطوم', countryAr: 'السودان', lat: 15.5007, lng: 32.5599, utcOffsetHours: 2, method: 'egyptian' },
  { id: 'tripoli', nameAr: 'طرابلس', countryAr: 'ليبيا', lat: 32.8872, lng: 13.1913, utcOffsetHours: 2, method: 'egyptian' },
  { id: 'tunis', nameAr: 'تونس', countryAr: 'تونس', lat: 36.8065, lng: 10.1815, utcOffsetHours: 1, method: 'mwl' },
  { id: 'algiers', nameAr: 'الجزائر', countryAr: 'الجزائر', lat: 36.7538, lng: 3.0588, utcOffsetHours: 1, method: 'mwl' },
  { id: 'casablanca', nameAr: 'الدار البيضاء', countryAr: 'المغرب', lat: 33.5731, lng: -7.5898, utcOffsetHours: 1, method: 'mwl' },
  { id: 'rabat', nameAr: 'الرباط', countryAr: 'المغرب', lat: 34.0209, lng: -6.8416, utcOffsetHours: 1, method: 'mwl' },
  { id: 'nouakchott', nameAr: 'نواكشوط', countryAr: 'موريتانيا', lat: 18.0735, lng: -15.9582, utcOffsetHours: 0, method: 'mwl' },
  { id: 'mogadishu', nameAr: 'مقديشو', countryAr: 'الصومال', lat: 2.0469, lng: 45.3182, utcOffsetHours: 3, method: 'mwl' },
  // Wider Islamic World
  { id: 'istanbul', nameAr: 'إسطنبول', countryAr: 'تركيا', lat: 41.0082, lng: 28.9784, utcOffsetHours: 3, method: 'diyanet' },
  { id: 'ankara', nameAr: 'أنقرة', countryAr: 'تركيا', lat: 39.9334, lng: 32.8597, utcOffsetHours: 3, method: 'diyanet' },
  { id: 'jakarta', nameAr: 'جاكرتا', countryAr: 'إندونيسيا', lat: -6.2088, lng: 106.8456, utcOffsetHours: 7, method: 'mwl' },
  { id: 'kualalumpur', nameAr: 'كوالالمبور', countryAr: 'ماليزيا', lat: 3.139, lng: 101.6869, utcOffsetHours: 8, method: 'mwl' },
  { id: 'karachi', nameAr: 'كراتشي', countryAr: 'باكستان', lat: 24.8607, lng: 67.0011, utcOffsetHours: 5, method: 'karachi' },
  { id: 'london', nameAr: 'لندن', countryAr: 'بريطانيا', lat: 51.5074, lng: -0.1278, utcOffsetHours: 0, method: 'mwl' },
];

export const DEFAULT_CITY_ID = 'riyadh';

export function getCityById(id?: string): IslamicCity {
  return ISLAMIC_CITIES.find((c) => c.id === id) ?? ISLAMIC_CITIES[2]; // Riyadh default
}
