import { enabledSlots, localDate } from "@/lib/dates";
import { slotTime } from "@/lib/reminders";
import type { Snapshot } from "@/lib/types";

/** What the Android app offers. In a browser this is missing and everything falls back to the web. */
type PrayerNative = {
  sync(json: string): void;
  status(): string;
  askReminders(): void;
  appSettings(): void;
  testReminder(seconds: number): void;
  speak(text: string): void;
  pauseSpeech(): void;
  resumeSpeech(): void;
  stopSpeech(): void;
  saveText(name: string, text: string): void;
  sharePicture(base64: string, text: string): void;
  keepAwake(on: boolean): void;
  dusk(on: boolean): void;
};

declare global {
  interface Window {
    PrayerNative?: PrayerNative;
  }
}

export const native = typeof window === "undefined" ? undefined : window.PrayerNative;
export const SITE = "https://macdonaldchurchill.github.io/prayerpartner/";
export const APK = "https://github.com/macdonaldchurchill/prayerpartner/releases/latest/download/PrayerPartner.apk";

export type NativeStatus = { notify: boolean; exact: boolean; version: string };
export const nativeStatus = (): NativeStatus | null => (native ? (JSON.parse(native.status()) as NativeStatus) : null);

export function onNative(event: "status" | "speech-end", run: () => void) {
  window.addEventListener(`native:${event}`, run);
  return () => window.removeEventListener(`native:${event}`, run);
}

let sent = "";
/** Tells the phone when to ring. Times and what was prayed only: never the prayer request or a note. */
export function syncReminders(s: Snapshot) {
  if (!native) return;
  const date = localDate();
  const quiet = new Set(s.completions.filter((c) => c.date === date).map((c) => c.slot));
  if (s.runtime.date === date) s.runtime.dismissed.forEach((slot) => quiet.add(slot));
  const json = JSON.stringify({
    active: s.settings.onboarded,
    date,
    times: Object.fromEntries(enabledSlots(s.settings).map((slot) => [slot, slotTime(s.settings, slot)])),
    mode: s.settings.mode,
    intervalMin: s.settings.intervalMin,
    sound: s.settings.sound,
    vibrate: s.settings.vibrate,
    quiet: [...quiet],
    snoozeUntil: s.runtime.date === date ? s.runtime.snoozeUntil : {},
  });
  if (json === sent) return;
  sent = json;
  native.sync(json);
}
