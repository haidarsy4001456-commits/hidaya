import { describe, expect, it, beforeEach } from 'vitest';
import {
  COMPANION_MOODS,
  COMPANION_SUGGESTIONS,
  addSpiritualReflection,
  deleteSpiritualReflection,
  getSuggestionsForMood,
  loadSpiritualReflections,
} from '../data/spiritualCompanion';

describe('spiritualCompanion offline engine', () => {
  beforeEach(() => {
    const store = new Map<string, string>();
    (globalThis as unknown as { window: { localStorage: Storage } }).window = {
      localStorage: {
        getItem: (k: string) => store.get(k) ?? null,
        setItem: (k: string, v: string) => {
          store.set(k, String(v));
        },
        removeItem: (k: string) => {
          store.delete(k);
        },
        clear: () => store.clear(),
        key: (i: number) => Array.from(store.keys())[i] ?? null,
        get length() {
          return store.size;
        },
      },
    };
  });

  it('provides curated offline suggestions for every mood', () => {
    for (const mood of COMPANION_MOODS) {
      const list = getSuggestionsForMood(mood.id, 'morning');
      expect(list.length).toBeGreaterThanOrEqual(3);
      expect(list.every((s) => s.mood === mood.id && s.textAr.trim().length > 0)).toBe(true);
    }
    expect(COMPANION_SUGGESTIONS.length).toBeGreaterThanOrEqual(24);
  });

  it('saves, loads, and deletes spiritual reflections locally', () => {
    expect(loadSpiritualReflections()).toEqual([]);

    const afterAdd1 = addSpiritualReflection('serenity', 'نية هدوء ورضا اليوم', 'ألا بذكر الله تطمئن القلوب');
    expect(afterAdd1).toHaveLength(1);
    expect(afterAdd1[0].mood).toBe('serenity');
    expect(afterAdd1[0].suggestionText).toBe('ألا بذكر الله تطمئن القلوب');

    const afterAdd2 = addSpiritualReflection('gratitude', 'الحمد لله على نعمة العافية');
    expect(afterAdd2).toHaveLength(2);

    const reloaded = loadSpiritualReflections();
    expect(reloaded).toHaveLength(2);

    const afterDelete = deleteSpiritualReflection(afterAdd1[0].id);
    expect(afterDelete).toHaveLength(1);
    expect(afterDelete[0].id).toBe(afterAdd2[0].id);
  });
});
