import { useEffect, useState } from "react";
import { localDate, shiftDate } from "@/lib/dates";
import { idbGet, idbSet } from "@/lib/local-db";
import { categoryLabel, type PrayerRequest, type SessionSlot } from "@/lib/types";

/**
 * The person's own prayers. The request goes to the prayer service (`server/partner`), which has Gemini
 * write three prayers for that person's day. They are kept on this phone, so the rest of the day works offline.
 */
export const PARTNER_URL: string = import.meta.env.VITE_PARTNER_URL ?? "";

export type PersonalPrayer = {
  title: string;
  lines: string[];
  verse: string;
  passage: { ref: string; text: string; reflection: string; teaching?: string[] };
  /** what to talk to God about, in the person's own words */
  speak?: string[];
  /** a psalm of praise, and a psalm of thanksgiving */
  worship?: { ref: string; text: string };
  thanks?: { ref: string; text: string };
  praise: string;
};
export type PersonalDay = Record<SessionSlot, PersonalPrayer> & { care: boolean };
type Saved = { install: string; days: Record<string, PersonalDay>; used: string[]; openings?: string[] };

// The words themselves are part of the name, so a changed request always gets new prayers.
const keyOf = (request: PrayerRequest, date: string) => `${date}|${request.category}|${request.text}`;
const load = async (): Promise<Saved> => (await idbGet<Saved>("partner")) ?? { install: crypto.randomUUID(), days: {}, used: [] };
const writing = new Map<string, Promise<PersonalDay>>();

const dayNumber = (request: PrayerRequest, date: string) =>
  Math.max(1, Math.round((Date.parse(`${date}T12:00:00`) - Date.parse(`${localDate(new Date(request.createdAt))}T12:00:00`)) / 86400000) + 1);

export function prayersFor(request: PrayerRequest, date: string): Promise<PersonalDay> {
  const key = keyOf(request, date);
  let job = writing.get(key);
  if (!job) {
    job = write(key, request, date).finally(() => writing.delete(key));
    writing.set(key, job);
  }
  return job;
}

async function write(key: string, request: PrayerRequest, date: string) {
  const saved = await load();
  const kept = saved.days[key];
  // A day saved by an older app has no teaching: it is fetched again, and only used if that fails
  if (kept?.morning.passage.teaching) return kept;
  const res = await fetch(PARTNER_URL, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      v: 1,
      install: saved.install,
      date,
      request: request.text,
      category: categoryLabel(request.category),
      day: dayNumber(request, date),
      recent: saved.used.slice(-240),
      openings: (saved.openings ?? []).slice(-30),
    }),
    signal: AbortSignal.timeout(130000),
  }).catch((e) => {
    if (kept) return null;
    throw e;
  });
  if (kept && !res?.ok) return kept;
  if (!res) throw new Error("offline");
  if (!res.ok) {
    const failed = (await res.json().catch(() => ({}))) as { care?: boolean };
    throw Object.assign(new Error(String(res.status)), { care: failed.care === true });
  }
  const day = (await res.json()) as PersonalDay;
  const now = await load();
  const cutoff = shiftDate(localDate(), -1);
  const prayers = [day.morning, day.afternoon, day.night];
  await idbSet("partner", {
    install: saved.install,
    days: { ...Object.fromEntries(Object.entries(now.days).filter(([k]) => k.slice(0, 10) >= cutoff)), [key]: day },
    used: [...now.used, ...prayers.flatMap((p) => [p.title, p.verse, p.passage.ref, p.worship?.ref ?? "", p.thanks?.ref ?? ""]).filter(Boolean)].slice(-240),
    openings: [...(now.openings ?? []), ...prayers.map((p) => begins(p.lines))].slice(-30),
  } satisfies Saved);
  return day;
}

const begins = (lines: string[]) => lines[0].split(/(?<=[.!?])\s+/).slice(0, 2).join(" ").slice(0, 150);

/** With no internet: a prayer kept in the app that this person has not had yet, or null when all have been used. */
export async function spareTitle(titles: string[]) {
  const saved = await load();
  const title = titles.find((t) => !saved.used.includes(t)) ?? null;
  if (title) await idbSet("partner", { ...saved, used: [...saved.used, title] } satisfies Saved);
  return title;
}

export const forgetPrayers = () => idbSet("partner", undefined);

/** Writes ahead quietly: today's prayers, and tomorrow's once today's are being used, so early mornings need no internet. */
export function prepare(request: PrayerRequest | null, prayedToday: boolean) {
  if (!PARTNER_URL || !request) return;
  const today = localDate();
  prayersFor(request, today)
    .then(() => (prayedToday ? prayersFor(request, shiftDate(today, 1)) : undefined))
    .catch(() => undefined);
}

export type Partner = { state: "writing" | "off" } | { state: "away"; care: boolean } | { state: "ready"; prayer: PersonalPrayer; care: boolean };

export function usePartner(request: PrayerRequest | null, slot: SessionSlot, date: string): [Partner, () => void] {
  const [partner, setPartner] = useState<Partner>({ state: PARTNER_URL ? "writing" : "off" });
  const [turn, setTurn] = useState(0);
  useEffect(() => {
    if (!PARTNER_URL || !request) return;
    let here = true;
    setPartner({ state: "writing" });
    prayersFor(request, date).then(
      (day) => here && setPartner({ state: "ready", prayer: day[slot], care: day.care }),
      (e: { care?: boolean }) => here && setPartner({ state: "away", care: e?.care === true }),
    );
    return () => {
      here = false;
    };
  }, [request, slot, date, turn]);
  return [partner, () => setTurn((n) => n + 1)];
}
