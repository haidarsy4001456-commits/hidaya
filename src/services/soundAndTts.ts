import type { HapticStrength, QuietHoursConfig, ReminderAlertMode } from '../types/hidaya';

let audioCtx: AudioContext | null = null;
let audioLock = false;

function getAudioContext(): AudioContext | null {
  if (typeof window === 'undefined') return null;
  if (!audioCtx) {
    const Ctor =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!Ctor) return null;
    audioCtx = new Ctor();
  }
  if (audioCtx.state === 'suspended') {
    void audioCtx.resume().catch(() => undefined);
  }
  return audioCtx;
}

export function triggerHaptic(
  kind: 'tap' | 'cycle' = 'tap',
  strength: HapticStrength = 'medium'
): void {
  if (strength === 'off') return;
  const tapMs = strength === 'light' ? 8 : strength === 'strong' ? 28 : 15;
  try {
    if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
      navigator.vibrate(kind === 'cycle' ? [tapMs + 14, 38, tapMs + 28] : tapMs);
    }
  } catch {
    // Ignore unsupported vibration API
  }
}

export function playTapClickSound(mechanical = false): void {
  const ctx = getAudioContext();
  if (!ctx) return;
  try {
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = mechanical ? 'triangle' : 'sine';
    const startFreq = mechanical ? 640 : 480;
    const endFreq = mechanical ? 180 : 280;
    osc.frequency.setValueAtTime(startFreq, ctx.currentTime);
    osc.frequency.exponentialRampToValueAtTime(endFreq, ctx.currentTime + 0.045);
    gain.gain.setValueAtTime(0.08, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.055);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.06);
  } catch {
    // Ignore audio context restriction
  }
}

export function playCycleCompleteChime(): void {
  const ctx = getAudioContext();
  if (!ctx) return;
  try {
    const notes = [523.25, 659.25, 783.99];
    notes.forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.value = freq;
      const start = ctx.currentTime + idx * 0.12;
      gain.gain.setValueAtTime(0.001, start);
      gain.gain.exponentialRampToValueAtTime(0.11, start + 0.03);
      gain.gain.exponentialRampToValueAtTime(0.001, start + 0.36);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(start);
      osc.stop(start + 0.38);
    });
  } catch {
    // Ignore
  }
}

export interface AudioPlaybackCallbacks {
  onStart?: () => void;
  onEnd?: () => void;
  onError?: () => void;
}

export interface SpeakOptions extends AudioPlaybackCallbacks {
  rate?: number;
  volume?: number;
  pitch?: number;
}

let activeSpeechTimeout: number | null = null;

function clearSpeechTimeout(): void {
  if (activeSpeechTimeout !== null && typeof window !== 'undefined') {
    window.clearTimeout(activeSpeechTimeout);
    activeSpeechTimeout = null;
  }
}

export function speakArabicText(text: string, options: SpeakOptions = {}): boolean {
  if (typeof window === 'undefined' || !('speechSynthesis' in window)) {
    options.onError?.();
    return false;
  }
  const cleanText = text.trim();
  if (!cleanText) {
    options.onEnd?.();
    return false;
  }
  try {
    clearSpeechTimeout();
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(cleanText);
    utterance.lang = 'ar-SA';
    utterance.rate = Math.min(1.5, Math.max(0.65, options.rate ?? 0.95));
    utterance.volume = Math.min(1, Math.max(0.1, options.volume ?? 1));
    utterance.pitch = options.pitch ?? 1;
    const voices = window.speechSynthesis.getVoices();
    const arVoice =
      voices.find((v) => v.lang.toLowerCase() === 'ar-sa') ??
      voices.find((v) => v.lang.toLowerCase() === 'ar-eg') ??
      voices.find((v) => v.lang.toLowerCase().startsWith('ar'));
    if (arVoice) utterance.voice = arVoice;

    let finished = false;
    const finish = (isError: boolean) => {
      if (finished) return;
      finished = true;
      clearSpeechTimeout();
      if (isError) options.onError?.();
      else options.onEnd?.();
    };

    utterance.onstart = () => options.onStart?.();
    utterance.onend = () => finish(false);
    utterance.onerror = () => finish(true);

    window.speechSynthesis.speak(utterance);
    options.onStart?.();

    // Safety fallback timer in case a browser silently drops utterance.onend
    const estMs = Math.max(2800, Math.min(45000, Math.round((cleanText.length * 115) / utterance.rate)));
    activeSpeechTimeout = window.setTimeout(() => finish(false), estMs);
    return true;
  } catch {
    clearSpeechTimeout();
    options.onError?.();
    return false;
  }
}

let activeAudioElement: HTMLAudioElement | null = null;

export function isAudioPlaying(): boolean {
  return audioLock || activeAudioElement !== null;
}

export function stopActiveAudio(): void {
  audioLock = false;
  clearSpeechTimeout();
  if (activeAudioElement) {
    try {
      activeAudioElement.pause();
      activeAudioElement.currentTime = 0;
    } catch {
      // Ignore
    }
    activeAudioElement = null;
  }
  if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
    try {
      window.speechSynthesis.cancel();
    } catch {
      // Ignore
    }
  }
}

export function playAudioClip(
  audioUrl: string,
  callbacks?: { onStart?: () => void; onEnd?: () => void; onError?: () => void }
): boolean {
  if (typeof window === 'undefined' || typeof Audio === 'undefined') {
    callbacks?.onError?.();
    return false;
  }
  try {
    stopActiveAudio();
    const audio = new Audio(audioUrl);
    audio.preload = 'auto';
    audioLock = true;
    audio.onended = () => {
      audioLock = false;
      if (activeAudioElement === audio) activeAudioElement = null;
      callbacks?.onEnd?.();
    };
    audio.onerror = () => {
      audioLock = false;
      if (activeAudioElement === audio) activeAudioElement = null;
      callbacks?.onError?.();
    };
    activeAudioElement = audio;
    const playPromise = audio.play();
    callbacks?.onStart?.();
    if (playPromise !== undefined) {
      playPromise.catch(() => {
        audioLock = false;
        if (activeAudioElement === audio) activeAudioElement = null;
        callbacks?.onError?.();
      });
    }
    return true;
  } catch {
    audioLock = false;
    callbacks?.onError?.();
    return false;
  }
}

/**
 * Fallback chain for Salawat playback with duplicate-audio prevention:
 * 1. User-imported local mp3/m4a (data URL)
 * 2. Bundled res/raw equivalent salawat_voice.m4a
 * 3. Arabic Web Speech API TTS
 */
export function playSalawatWithFallback(
  sources: { customDataUrl?: string; bundledUrl: string; fallbackText?: string },
  callbacks?: { onStart?: () => void; onEnd?: () => void; onError?: () => void }
): void {
  if (audioLock) return;
  const fallbackToTts = () => {
    const text = sources.fallbackText ?? 'صَلِّ عَلَى مُحَمَّدٍ';
    const ok = speakArabicText(text);
    if (ok) {
      callbacks?.onStart?.();
      window.setTimeout(() => callbacks?.onEnd?.(), 2600);
    } else {
      playCycleCompleteChime();
      callbacks?.onError?.();
    }
  };
  const tryBundled = () => {
    playAudioClip(sources.bundledUrl, {
      onStart: callbacks?.onStart,
      onEnd: callbacks?.onEnd,
      onError: fallbackToTts,
    });
  };
  if (sources.customDataUrl) {
    playAudioClip(sources.customDataUrl, {
      onStart: callbacks?.onStart,
      onEnd: callbacks?.onEnd,
      onError: tryBundled,
    });
  } else {
    tryBundled();
  }
}

export function previewReminderAlert(
  mode: ReminderAlertMode,
  text: string,
  audioUrl?: string
): void {
  if (mode === 'silent') return;
  if (audioUrl) {
    playAudioClip(audioUrl, {
      onError: () => {
        if (mode === 'tts') {
          if (!speakArabicText(text)) playCycleCompleteChime();
        } else {
          playCycleCompleteChime();
        }
      },
    });
    return;
  }
  if (mode === 'chime') {
    playCycleCompleteChime();
  } else if (mode === 'tts') {
    const ok = speakArabicText(text);
    if (!ok) playCycleCompleteChime();
  }
}

function toMinutes(hhmm: string): number {
  const [h, m] = hhmm.split(':').map(Number);
  return (h || 0) * 60 + (m || 0);
}

/**
 * Checks whether a given HH:mm reminder time falls inside the Quiet Hours window
 * (handles overnight windows such as 23:00 -> 05:00 properly).
 */
export function isTimeInQuietHours(hhmm: string, quietHours: QuietHoursConfig): boolean {
  if (!quietHours.enabled) return false;
  const target = toMinutes(hhmm);
  const start = toMinutes(quietHours.startHHMM);
  const end = toMinutes(quietHours.endHHMM);
  if (start === end) return false;
  if (start < end) {
    return target >= start && target < end;
  }
  return target >= start || target < end;
}

export function isQuietHoursActiveNow(
  quietHours: QuietHoursConfig,
  date: Date = new Date()
): boolean {
  const hhmm = `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
  return isTimeInQuietHours(hhmm, quietHours);
}

export function shouldSilenceForQuietHours(
  hhmm: string,
  quietHours: QuietHoursConfig,
  isPrayer = false
): boolean {
  if (!quietHours.enabled) return false;
  if (isPrayer && (quietHours.allowPrayersDuringQuietHours ?? true)) {
    return false;
  }
  return isTimeInQuietHours(hhmm, quietHours);
}

export function computePrePrayerMinute(
  prayerMinutesSinceMidnight: number,
  offsetMinutes: number
): { hhmm: string; minutesSinceMidnight: number } {
  const safeOffset = Math.max(0, Math.round(offsetMinutes));
  const norm = (((Math.round(prayerMinutesSinceMidnight) - safeOffset) % 1440) + 1440) % 1440;
  const hh = Math.floor(norm / 60);
  const mm = norm % 60;
  return {
    hhmm: `${String(hh).padStart(2, '0')}:${String(mm).padStart(2, '0')}`,
    minutesSinceMidnight: norm,
  };
}

export function formatLocalDateKey(date: Date = new Date()): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}
