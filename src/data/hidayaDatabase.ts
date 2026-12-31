import type {
  AppPreferences,
  DhikrEntity,
  ReminderEntity,
  TasbihLogEntity,
} from '../types/hidaya';
import {
  DEFAULT_ATHKAR_SEED,
  DEFAULT_PREFERENCES,
  DEFAULT_REMINDERS_SEED,
  SALAWAT_AUDIO_URL,
} from './seedAthkar';

const DB_NAME = 'hidaya_room_db_v2';
const DB_VERSION = 1;
const STORE_ATHKAR = 'athkar';
const STORE_LOGS = 'logs';
const STORE_REMINDERS = 'reminders';
const PREFS_KEY = 'hidaya_datastore_prefs_v2';

const LS_ATHKAR = 'hidaya_ls_athkar_v2';
const LS_LOGS = 'hidaya_ls_logs_v2';
const LS_REMINDERS = 'hidaya_ls_reminders_v2';

function hasIndexedDb(): boolean {
  return typeof indexedDB !== 'undefined';
}

let cachedDbPromise: Promise<IDBDatabase> | null = null;

function openDatabase(): Promise<IDBDatabase> {
  if (cachedDbPromise) return cachedDbPromise;
  cachedDbPromise = new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_ATHKAR)) {
        db.createObjectStore(STORE_ATHKAR, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORE_LOGS)) {
        db.createObjectStore(STORE_LOGS, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORE_REMINDERS)) {
        db.createObjectStore(STORE_REMINDERS, { keyPath: 'id' });
      }
    };
    req.onsuccess = () => {
      const db = req.result;
      db.onversionchange = () => {
        db.close();
        cachedDbPromise = null;
      };
      db.onclose = () => {
        cachedDbPromise = null;
      };
      resolve(db);
    };
    req.onerror = () => {
      cachedDbPromise = null;
      reject(req.error);
    };
  });
  return cachedDbPromise;
}

async function idbGetAll<T>(storeName: string, lsFallbackKey: string): Promise<T[]> {
  if (hasIndexedDb()) {
    try {
      const db = await openDatabase();
      return await new Promise<T[]>((resolve, reject) => {
        const tx = db.transaction(storeName, 'readonly');
        const req = tx.objectStore(storeName).getAll();
        req.onsuccess = () => resolve((req.result as T[]) ?? []);
        req.onerror = () => reject(req.error);
      });
    } catch {
      // Fallback to localStorage
    }
  }
  try {
    const raw = localStorage.getItem(lsFallbackKey);
    return raw ? (JSON.parse(raw) as T[]) : [];
  } catch {
    return [];
  }
}

async function idbReplaceAll<T extends { id: string }>(
  storeName: string,
  items: T[],
  lsFallbackKey: string
): Promise<void> {
  try {
    localStorage.setItem(lsFallbackKey, JSON.stringify(items));
  } catch {
    // Ignore storage quota issues
  }
  if (!hasIndexedDb()) return;
  try {
    const db = await openDatabase();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(storeName, 'readwrite');
      const store = tx.objectStore(storeName);
      store.clear();
      for (const item of items) {
        store.put(item);
      }
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch {
    // Fallback already written
  }
}

async function idbPutOne<T extends { id: string }>(
  storeName: string,
  item: T,
  lsFallbackKey: string
): Promise<void> {
  if (hasIndexedDb()) {
    try {
      const db = await openDatabase();
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(storeName, 'readwrite');
        tx.objectStore(storeName).put(item);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
      return;
    } catch {
      // Fallback below
    }
  }
  const existing = await idbGetAll<T>(storeName, lsFallbackKey);
  const idx = existing.findIndex((i) => i.id === item.id);
  const next = idx >= 0 ? existing.map((i, k) => (k === idx ? item : i)) : [...existing, item];
  try {
    localStorage.setItem(lsFallbackKey, JSON.stringify(next));
  } catch {
    // Ignore
  }
}

async function idbDeleteOne(
  storeName: string,
  id: string,
  lsFallbackKey: string
): Promise<void> {
  if (hasIndexedDb()) {
    try {
      const db = await openDatabase();
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(storeName, 'readwrite');
        tx.objectStore(storeName).delete(id);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
      return;
    } catch {
      // Fallback below
    }
  }
  const existing = await idbGetAll<{ id: string }>(storeName, lsFallbackKey);
  const next = existing.filter((i) => i.id !== id);
  try {
    localStorage.setItem(lsFallbackKey, JSON.stringify(next));
  } catch {
    // Ignore
  }
}

export const hidayaDb = {
  async loadAll(): Promise<{
    athkar: DhikrEntity[];
    logs: TasbihLogEntity[];
    reminders: ReminderEntity[];
    preferences: AppPreferences;
  }> {
    let athkar = await idbGetAll<DhikrEntity>(STORE_ATHKAR, LS_ATHKAR);
    let reminders = await idbGetAll<ReminderEntity>(STORE_REMINDERS, LS_REMINDERS);
    const logs = await idbGetAll<TasbihLogEntity>(STORE_LOGS, LS_LOGS);

    if (athkar.length === 0) {
      athkar = DEFAULT_ATHKAR_SEED;
      await idbReplaceAll(STORE_ATHKAR, athkar, LS_ATHKAR);
    } else {
      const existingIds = new Set(athkar.map((item) => item.id));
      const newOfficial = DEFAULT_ATHKAR_SEED.filter((item) => !existingIds.has(item.id));
      athkar = [...athkar, ...newOfficial].map((item) =>
        item.id === 'dhikr-salawat' && !item.audioUrl
          ? { ...item, audioUrl: SALAWAT_AUDIO_URL }
          : item
      );
      athkar.sort((a, b) => a.sortOrder - b.sortOrder);
      if (newOfficial.length > 0) {
        await idbReplaceAll(STORE_ATHKAR, athkar, LS_ATHKAR);
      }
    }

    if (reminders.length === 0) {
      reminders = DEFAULT_REMINDERS_SEED;
      await idbReplaceAll(STORE_REMINDERS, reminders, LS_REMINDERS);
    } else {
      reminders = reminders.map((item) =>
        item.id === 'rem-salawat' && !item.audioUrl
          ? { ...item, audioUrl: SALAWAT_AUDIO_URL }
          : item
      );
    }

    const preferences = this.loadPreferences();
    return { athkar, logs, reminders, preferences };
  },

  upsertDhikr: (item: DhikrEntity) => idbPutOne(STORE_ATHKAR, item, LS_ATHKAR),
  deleteDhikr: (id: string) => idbDeleteOne(STORE_ATHKAR, id, LS_ATHKAR),
  replaceAthkar: (items: DhikrEntity[]) => idbReplaceAll(STORE_ATHKAR, items, LS_ATHKAR),

  upsertLog: (item: TasbihLogEntity) => idbPutOne(STORE_LOGS, item, LS_LOGS),
  replaceLogs: (items: TasbihLogEntity[]) => idbReplaceAll(STORE_LOGS, items, LS_LOGS),

  upsertReminder: (item: ReminderEntity) => idbPutOne(STORE_REMINDERS, item, LS_REMINDERS),
  deleteReminder: (id: string) => idbDeleteOne(STORE_REMINDERS, id, LS_REMINDERS),
  replaceReminders: (items: ReminderEntity[]) => idbReplaceAll(STORE_REMINDERS, items, LS_REMINDERS),

  loadPreferences(): AppPreferences {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      if (!raw) return DEFAULT_PREFERENCES;
      const parsed = JSON.parse(raw) as Partial<AppPreferences>;
      return {
        ...DEFAULT_PREFERENCES,
        ...parsed,
        salawatSchedule: {
          ...DEFAULT_PREFERENCES.salawatSchedule,
          ...(parsed.salawatSchedule ?? {}),
        },
        quietHours: {
          ...DEFAULT_PREFERENCES.quietHours,
          ...(parsed.quietHours ?? {}),
        },
      };
    } catch {
      return DEFAULT_PREFERENCES;
    }
  },

  savePreferences(prefs: AppPreferences): void {
    try {
      localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
    } catch {
      // Ignore quota exceptions
    }
  },
};
