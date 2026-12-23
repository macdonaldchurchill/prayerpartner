import type { Completion, SessionSlot } from "./types.ts";

export type FlockStats = {
  bestStreak: number;
  prayers: number;
  fullDays: number;
  mornings: number;
  nights: number;
};

type Measure = keyof FlockStats;
export type Sheep = { id: string; name: string; hint: string; measure: Measure; need: number };

/** Sheep are earned by praying and never taken back. Order is roughly easiest first. */
export const FLOCK: Sheep[] = [
  { id: "lamb", name: "Little Lamb", hint: "Yours from day one", measure: "prayers", need: 0 },
  { id: "bell", name: "Bell", hint: "Fill 1 whole day", measure: "fullDays", need: 1 },
  { id: "cloud", name: "Cloud", hint: "3 days in a row", measure: "bestStreak", need: 3 },
  { id: "star", name: "Star", hint: "7 prayers", measure: "prayers", need: 7 },
  { id: "sunrise", name: "Sunrise", hint: "7 mornings", measure: "mornings", need: 7 },
  { id: "night", name: "Night Watch", hint: "7 nights", measure: "nights", need: 7 },
  { id: "rain", name: "Rain", hint: "7 days in a row", measure: "bestStreak", need: 7 },
  { id: "flower", name: "Meadow", hint: "Fill 10 whole days", measure: "fullDays", need: 10 },
  { id: "shepherd", name: "Shepherd", hint: "30 prayers", measure: "prayers", need: 30 },
  { id: "leaf", name: "Olive Leaf", hint: "14 days in a row", measure: "bestStreak", need: 14 },
  { id: "scarf", name: "Winter", hint: "60 prayers", measure: "prayers", need: 60 },
  { id: "crown", name: "Crown", hint: "30 days in a row", measure: "bestStreak", need: 30 },
];

function next(date: string) {
  const [y, m, d] = date.split("-").map(Number);
  const n = new Date(y, m - 1, d + 1);
  return `${n.getFullYear()}-${String(n.getMonth() + 1).padStart(2, "0")}-${String(n.getDate()).padStart(2, "0")}`;
}

export function flockStats(completions: Completion[], slots: SessionSlot[]): FlockStats {
  const byDay = new Map<string, Set<SessionSlot>>();
  for (const c of completions) byDay.set(c.date, (byDay.get(c.date) ?? new Set()).add(c.slot));
  const full = [...byDay].filter(([, kept]) => slots.every((slot) => kept.has(slot))).map(([date]) => date).sort();
  let bestStreak = 0;
  let run = 0;
  full.forEach((date, i) => {
    run = i > 0 && next(full[i - 1]) === date ? run + 1 : 1;
    bestStreak = Math.max(bestStreak, run);
  });
  return {
    bestStreak,
    prayers: completions.length,
    fullDays: full.length,
    mornings: completions.filter((c) => c.slot === "morning").length,
    nights: completions.filter((c) => c.slot === "night").length,
  };
}

export const owns = (sheep: Sheep, stats: FlockStats) => stats[sheep.measure] >= sheep.need;

/** Every sheep reached now, plus any earned before (a changed goal never takes one back). */
export function ownedIds(stats: FlockStats, earned: string[] = []) {
  return FLOCK.filter((s) => owns(s, stats) || earned.includes(s.id)).map((s) => s.id);
}

export function nextSheep(stats: FlockStats, earned: string[] = []) {
  return FLOCK.filter((s) => !owns(s, stats) && !earned.includes(s.id)).sort((a, b) => stats[b.measure] / b.need - stats[a.measure] / a.need)[0] ?? null;
}

export function sheepById(id: string) {
  return FLOCK.find((sheep) => sheep.id === id) ?? FLOCK[0];
}

export function goalPatch(kind: "quiet" | "ordinary" | "full") {
  if (kind === "quiet") return { morningOn: true, afternoonOn: false, nightOn: false };
  if (kind === "ordinary") return { morningOn: true, afternoonOn: false, nightOn: true };
  return { morningOn: true, afternoonOn: true, nightOn: true };
}
