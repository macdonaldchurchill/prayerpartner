import assert from "node:assert/strict";
import { test } from "node:test";
import { flockStats, FLOCK, nextSheep, ownedIds } from "./flock.ts";
import type { Completion, SessionSlot } from "./types.ts";

const ALL: SessionSlot[] = ["morning", "afternoon", "night"];
const day = (date: string, slots = ALL): Completion[] =>
  slots.map((slot) => ({ id: date + slot, date, slot, completedAt: "", requestId: "" }));

test("a broken streak does not take a sheep back", () => {
  const days = ["2026-12-29", "2026-12-30", "2026-12-31"].flatMap((d) => day(d));
  assert.ok(ownedIds(flockStats(days, ALL)).includes("cloud"));
  assert.ok(ownedIds(flockStats([...days, ...day("2027-01-09", ["morning"])], ALL)).includes("cloud"));
});
test("streaks run across a new year and stop at a gap", () => {
  const s = flockStats(["2026-12-30", "2026-12-31", "2027-01-01", "2027-01-03"].flatMap((d) => day(d)), ALL);
  assert.equal(s.bestStreak, 3);
  assert.equal(s.fullDays, 4);
});
test("raising the goal keeps earned sheep", () => {
  const stats = flockStats(day("2026-12-01", ["morning"]), ALL);
  assert.ok(!ownedIds(stats).includes("bell"));
  assert.ok(ownedIds(stats, ["bell"]).includes("bell"));
});
test("a new person starts with one sheep and has a next one", () => {
  const s = flockStats([], ALL);
  assert.deepEqual(ownedIds(s), ["lamb"]);
  assert.ok(nextSheep(s));
  assert.equal(new Set(FLOCK.map((x) => x.id)).size, FLOCK.length);
});
