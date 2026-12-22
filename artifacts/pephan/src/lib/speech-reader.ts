import { Capacitor, registerPlugin } from "@capacitor/core";

export type SpeechRateScope = "reconcile" | "today";

const SPEECH_RATE_KEYS: Record<SpeechRateScope, string> = {
  reconcile: "pephan_speech_rate",
  today: "pephan_speech_rate_today",
};

export const SPEECH_SETTINGS_EVENT = "pephan:speech-settings-changed";

export const SPEECH_RATE_MIN = 0.5;
export const SPEECH_RATE_MAX = 2.0;
export const SPEECH_RATE_STEP = 0.1;
export const SPEECH_RATE_DEFAULT = 1.0;

export function clampSpeechRate(rate: number): number {
  if (!Number.isFinite(rate)) return SPEECH_RATE_DEFAULT;
  return Math.round(Math.min(SPEECH_RATE_MAX, Math.max(SPEECH_RATE_MIN, rate)) * 10) / 10;
}

export function loadSpeechRate(scope: SpeechRateScope = "reconcile"): number {
  try {
    const raw = localStorage.getItem(SPEECH_RATE_KEYS[scope]);
    if (!raw) return SPEECH_RATE_DEFAULT;
    return clampSpeechRate(parseFloat(raw));
  } catch {
    return SPEECH_RATE_DEFAULT;
  }
}

export function saveSpeechRate(rate: number, scope: SpeechRateScope = "reconcile"): number {
  const next = clampSpeechRate(rate);
  try {
    localStorage.setItem(SPEECH_RATE_KEYS[scope], String(next));
    window.dispatchEvent(new CustomEvent(SPEECH_SETTINGS_EVENT, { detail: { scope, rate: next } }));
  } catch {}
  return next;
}

export function formatSpeechRate(rate: number): string {
  return `${clampSpeechRate(rate).toFixed(1)}x`;
}

export function formatNumberForSpeech(value: number): string {
  if (!Number.isFinite(value)) return "";
  if (Number.isInteger(value)) return String(value);
  return String(Math.round(value * 100) / 100).replace(".", " phẩy ");
}

interface NativeTtsPlugin {
  speak(options: { text: string; rate?: number; utteranceId?: string }): Promise<void>;
  stop(): Promise<void>;
}

const NativeTTS = registerPlugin<NativeTtsPlugin>("NativeTTS");

function hasNativeTTS(): boolean {
  try {
    if (Capacitor.isNativePlatform() && Capacitor.isPluginAvailable("NativeTTS")) {
      return true;
    }
    const cap = typeof window !== "undefined" ? (window as any).Capacitor : null;
    if (cap?.PluginHeaders?.some?.((h: any) => h?.name === "NativeTTS")) {
      return true;
    }
    return false;
  } catch {
    return false;
  }
}

function hasWebSpeech(): boolean {
  return typeof window !== "undefined" && "speechSynthesis" in window && typeof SpeechSynthesisUtterance !== "undefined";
}

export function isSpeechSupported(): boolean {
  return hasNativeTTS() || hasWebSpeech();
}

function pickVietnameseVoice(): SpeechSynthesisVoice | null {
  if (!hasWebSpeech()) return null;
  try {
    const voices = window.speechSynthesis.getVoices();
    if (!voices || voices.length === 0) return null;
    const exact = voices.find((v) => v.lang.toLowerCase() === "vi-vn");
    if (exact) return exact;
    const prefix = voices.find((v) => v.lang.toLowerCase().startsWith("vi"));
    if (prefix) return prefix;
    return null;
  } catch {
    return null;
  }
}

let activeRunId = 0;
let activeTimer: number | null = null;
let uttCounter = 0;

function clearActiveTimer() {
  if (activeTimer !== null) {
    window.clearTimeout(activeTimer);
    activeTimer = null;
  }
}

export function stopSpeaking(): void {
  activeRunId += 1;
  clearActiveTimer();
  if (hasNativeTTS()) {
    NativeTTS.stop().catch(() => {});
  }
  if (!hasWebSpeech()) return;
  try {
    window.speechSynthesis.cancel();
  } catch {}
}

export function speakSingle(text: string, rate?: number, onEnd?: () => void): void {
  if (!isSpeechSupported() || !text.trim()) {
    onEnd?.();
    return;
  }
  stopSpeaking();
  const runId = activeRunId;
  const effRate = clampSpeechRate(rate ?? loadSpeechRate());

  let finished = false;
  const finish = () => {
    if (finished) return;
    finished = true;
    if (runId === activeRunId) onEnd?.();
  };

  if (hasNativeTTS()) {
    const utteranceId = `utt_${++uttCounter}`;
    NativeTTS.speak({ text, rate: effRate, utteranceId })
      .then(finish)
      .catch(finish);
    return;
  }

  try {
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = "vi-VN";
    utter.rate = effRate;
    const voice = pickVietnameseVoice();
    if (voice) utter.voice = voice;

    utter.onend = finish;
    utter.onerror = finish;
    window.speechSynthesis.speak(utter);
  } catch {
    finish();
  }
}

export interface SpeechSequenceItem {
  text: string;
  key?: string;
  pauseMs?: number;
}

export interface SpeakSequenceOptions {
  rate?: number;
  onItem?: (key: string | null, index: number) => void;
  onDone?: () => void;
}

export function speakSequence(items: SpeechSequenceItem[], opts: SpeakSequenceOptions = {}): () => void {
  stopSpeaking();
  const runId = activeRunId;

  const validItems = items.filter((it) => it.text && it.text.trim().length > 0);
  if (!isSpeechSupported() || validItems.length === 0) {
    opts.onItem?.(null, -1);
    opts.onDone?.();
    return () => {};
  }

  const effRate = clampSpeechRate(opts.rate ?? loadSpeechRate());
  const useNative = hasNativeTTS();
  const voice = useNative ? null : pickVietnameseVoice();

  const speakAt = (idx: number) => {
    if (runId !== activeRunId) return;
    if (idx >= validItems.length) {
      opts.onItem?.(null, -1);
      opts.onDone?.();
      return;
    }

    const item = validItems[idx];
    opts.onItem?.(item.key ?? null, idx);

    let advanced = false;
    const advance = () => {
      if (advanced || runId !== activeRunId) return;
      advanced = true;
      const baseGap = item.pauseMs ?? 150;
      const scaledGap = Math.max(60, Math.round(baseGap / Math.max(0.7, Math.min(1.8, effRate))));
      activeTimer = window.setTimeout(() => speakAt(idx + 1), scaledGap);
    };

    if (useNative) {
      const utteranceId = `utt_${++uttCounter}`;
      NativeTTS.speak({ text: item.text, rate: effRate, utteranceId })
        .then(advance)
        .catch(advance);
      return;
    }

    try {
      const utter = new SpeechSynthesisUtterance(item.text);
      utter.lang = "vi-VN";
      utter.rate = effRate;
      if (voice) utter.voice = voice;

      utter.onend = advance;
      utter.onerror = advance;
      window.speechSynthesis.speak(utter);
    } catch {
      opts.onItem?.(null, -1);
      opts.onDone?.();
    }
  };

  speakAt(0);

  return () => {
    if (runId === activeRunId) {
      stopSpeaking();
      opts.onItem?.(null, -1);
    }
  };
}
