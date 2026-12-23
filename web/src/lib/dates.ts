import type { Completion, SessionSlot } from "@/lib/types";

export function localDate(d = new Date()) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function shortDay(date: string) {
  const [y, m, d] = date.split("-").map(Number);
  return new Date(y, m - 1, d).toLocaleDateString(undefined, { weekday: "short" }).slice(0, 2);
}

export function dayNum(date: string) {
  return Number(date.slice(-2));
}

export function lastDays(n: number, from = new Date()) {
  const days: string[] = [];
  for (let i = n - 1; i >= 0; i--) {
    const d = new Date(from);
    d.setDate(d.getDate() - i);
    days.push(localDate(d));
  }
  return days;
}

export function enabledSlots(flags: { morningOn: boolean; afternoonOn: boolean; nightOn: boolean }): SessionSlot[] {
  const slots = (["morning", "afternoon", "night"] as const).filter((slot) => flags[`${slot}On`]);
  return slots.length ? [...slots] : ["morning"];
}

export function goalPercent(completions: Completion[], date: string, slots: SessionSlot[]) {
  if (!slots.length) return 0;
  const kept = slots.filter((slot) => isKept(completions, date, slot)).length;
  return Math.round((kept / slots.length) * 100);
}

export function shiftDate(date: string, days: number) {
  const [y, m, d] = date.split("-").map(Number);
  const next = new Date(y, m - 1, d);
  next.setDate(next.getDate() + days);
  return localDate(next);
}

export function prayerStreak(completions: Completion[], slots: SessionSlot[], today = localDate()) {
  const done = (date: string) => slots.every((slot) => isKept(completions, date, slot));
  let cursor = done(today) ? today : shiftDate(today, -1);
  let count = 0;
  while (done(cursor) && count < 800) {
    count += 1;
    cursor = shiftDate(cursor, -1);
  }
  return count;
}

export function isKept(completions: Completion[], date: string, slot: SessionSlot) {
  return completions.some((c) => c.date === date && c.slot === slot);
}

export function nextOpenSlot(completions: Completion[], date: string, slots?: SessionSlot[]): SessionSlot {
  const order = slots?.length ? slots : (["morning", "afternoon", "night"] as const);
  return order.find((slot) => !isKept(completions, date, slot)) ?? order[0];
}

export function minutesOf(time: string) {
  const [h, m] = time.split(":").map(Number);
  return (h || 0) * 60 + (m || 0);
}
