import type { CategoryId, SessionSlot } from "./types.ts";
import data from "./liturgy.json" with { type: "json" };

/**
 * The six steps of a time of prayer, from the owner's first product document (docs/PRD.md, section 6):
 * opening prayer, the Word, praise and worship, meditation, personal prayer, thanksgiving.
 * The readings here come from the approved library made with him. Bible words are the World English Bible.
 */
export const STAGES = ["opening", "word", "worship", "still", "personal", "thanks"] as const;
export type Stage = (typeof STAGES)[number] | "amen";
export const STAGE_TITLE: Record<Stage, string> = {
  opening: "Opening Prayer",
  word: "The Word",
  worship: "Praise and Worship",
  still: "Meditation",
  personal: "Personal Prayer",
  thanks: "Thanksgiving",
  amen: "Amen",
};

export type Reading = { ref: string; text: string; intro?: string };
type Hymn = Reading & { slot?: string };
const THEME: Record<CategoryId, keyof typeof data.passages> = {
  provision: "PROVISION_AND_WORK",
  health: "HEALING_AND_HEALTH",
  family: "FAMILY_AND_RELATIONSHIPS",
  guidance: "GUIDANCE_AND_DECISIONS",
  peace: "PEACE_AND_ANXIETY",
  salvation: "SALVATION_OF_A_LOVED_ONE",
  breakthrough: "BREAKTHROUGH_AND_WAITING",
  other: "OTHER",
};
const SLOTS: SessionSlot[] = ["morning", "afternoon", "night"];
/** Counts every prayer time there has ever been, so a list is walked from end to end before it starts again. */
const turnOf = (slot: SessionSlot, date: string) => (Math.floor(Date.parse(`${date}T00:00:00Z`) / 86400000) || 0) * 3 + SLOTS.indexOf(slot);
const at = <T,>(list: T[], n: number) => list[n % list.length];

/** Used when a reading chosen for the person is not there, for example with no internet. */
export const wordFor = (category: CategoryId, slot: SessionSlot, date: string): Reading =>
  at([...data.passages[THEME[category]], ...data.passages.ANY], turnOf(slot, date));
export const psalmFor = (slot: SessionSlot, date: string): Reading => at(data.praise, turnOf(slot, date));
export const thanksFor = (slot: SessionSlot, date: string): Reading => at(data.thanks, turnOf(slot, date));

/** A psalm of praise and a hymn take turns, as in the first version. Null when it is the psalm's turn. */
export function hymnFor(slot: SessionSlot, date: string): Reading | null {
  const turn = turnOf(slot, date);
  if (turn % 2) return null;
  const hymns: Hymn[] = data.hymns;
  const n = Math.floor(turn / 2) % hymns.filter((h) => !h.slot).length;
  // A hymn for the morning or the night is only sung then
  return (n === 0 && hymns.find((h) => h.slot === slot)) || hymns.filter((h) => !h.slot)[n];
}

/** Words that invite the person to pray in their own words. */
export const speakFor = (slot: SessionSlot, date: string) => at(data.speak[slot], Math.floor(turnOf(slot, date) / 3));
