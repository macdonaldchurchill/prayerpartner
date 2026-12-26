import assert from "node:assert/strict";
import { test } from "node:test";
import { hymnFor, psalmFor, speakFor, STAGES, STAGE_TITLE, thanksFor, wordFor } from "./liturgy.ts";

const slots = ["morning", "afternoon", "night"] as const;
const days = Array.from({ length: 60 }, (_, i) => new Date(Date.UTC(2026, 11, 26 + i)).toISOString().slice(0, 10));

test("the six steps are in the owner's order", () => {
  assert.deepEqual(STAGES.map((s) => STAGE_TITLE[s]), ["Opening Prayer", "The Word", "Praise and Worship", "Meditation", "Personal Prayer", "Thanksgiving"]);
});

test("readings do not come back within days", () => {
  const all = days.flatMap((d) => slots.map((s) => [d, s] as const));
  const gap = (pick: (d: string, s: (typeof slots)[number]) => string | undefined) => {
    const last = new Map<string, number>();
    let least = Infinity;
    all.forEach(([d, s], i) => {
      const k = pick(d, s);
      if (!k) return;
      if (last.has(k)) least = Math.min(least, i - last.get(k)!);
      last.set(k, i);
    });
    return least / 3;
  };
  assert.ok(gap((d, s) => psalmFor(s, d).ref) >= 8);
  assert.ok(gap((d, s) => hymnFor(s, d)?.ref) >= 12);
  assert.ok(gap((d, s) => wordFor("provision", s, d).ref) >= 10);
  assert.ok(gap((d, s) => thanksFor(s, d).ref) >= 4);
  assert.ok(speakFor("night", days[0]).length > 20);
});
