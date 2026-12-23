import { minutesOf } from "@/lib/dates";
import { localDate, isKept } from "@/lib/dates";
import type { ReminderRuntime, SessionSlot, Settings, Snapshot } from "@/lib/types";
import { SLOTS } from "@/lib/types";

export function emptyRuntime(date: string): ReminderRuntime {
  return {
    date,
    dismissed: [],
    snoozeUntil: {},
    lastFired: {},
    fireCount: {},
    firedOnce: [],
    activeSlot: null,
  };
}

export function slotTime(settings: Settings, slot: SessionSlot) {
  if (slot === "morning") return settings.morningTime;
  if (slot === "afternoon") return settings.afternoonTime;
  return settings.nightTime;
}

export function slotEnabled(settings: Settings, slot: SessionSlot) {
  if (slot === "morning") return settings.morningOn;
  if (slot === "afternoon") return settings.afternoonOn;
  return settings.nightOn;
}

export function currentReminderSlot(settings: Settings, now = new Date()): SessionSlot | null {
  const mins = now.getHours() * 60 + now.getMinutes();
  let current: SessionSlot | null = null;
  for (const slot of SLOTS) {
    if (!slotEnabled(settings, slot)) continue;
    if (mins >= minutesOf(slotTime(settings, slot))) current = slot;
  }
  return current;
}

export function dueSlot(snapshot: Snapshot, now = new Date()): SessionSlot | null {
  const date = localDate(now);
  const runtime = snapshot.runtime.date === date ? snapshot.runtime : emptyRuntime(date);
  const slot = currentReminderSlot(snapshot.settings, now);
  if (!slot) return null;
  if (isKept(snapshot.completions, date, slot)) return null;
  if (runtime.dismissed.includes(slot)) return null;
  if (runtime.activeSlot === slot) return null;
  const snooze = runtime.snoozeUntil[slot] ?? 0;
  if (now.getTime() < snooze) return null;
  if (snapshot.settings.mode === "gentle" || snapshot.settings.mode === "focus") {
    if (runtime.firedOnce.includes(slot)) return null;
    return slot;
  }
  const count = runtime.fireCount[slot] ?? 0;
  if (count >= 8) return null;
  const last = runtime.lastFired[slot] ?? 0;
  const gap = snapshot.settings.intervalMin * 60 * 1000;
  if (last !== 0 && now.getTime() - last < gap) return null;
  return slot;
}
