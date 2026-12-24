import assert from "node:assert/strict";
import { test } from "node:test";
import { existsSync } from "node:fs";
import { voiceLines } from "../../scripts/voice-lines.ts";
import { book } from "./prayer-book.ts";
import { guidedPrayer, pagesOf, praiseFor } from "./prayers.ts";
import type { CategoryId } from "./types.ts";
import { clipId } from "./voice.ts";

test("every psalm and hymn is reached, and no day repeats one", () => {
  const seen = new Set<string>();
  for (let d = 1; d <= 28; d++) {
    const date = `2026-12-${String(d).padStart(2, "0")}`;
    const day = (["morning", "afternoon", "night"] as const).map((s) => praiseFor(s, date).kicker);
    assert.equal(new Set(day).size, 3, `${date}: ${day}`);
    day.forEach((k) => seen.add(k));
  }
  assert.equal(seen.size, 6);
});

const slots = ["morning", "afternoon", "night"] as const;
const days = Array.from({ length: 64 }, (_, i) => new Date(Date.UTC(2026, 11, 1 + i)).toISOString().slice(0, 10));

test("every prayer has a short title and its verse, and is used", () => {
  for (const [category, prayers] of Object.entries(book)) {
    for (const p of prayers) {
      assert.ok(p.title.split(" ").length <= 12, p.title);
      assert.ok(p.lines[1].includes(p.ref) && p.lines[1].includes("“"), p.title);
      p.lines.forEach((line) => assert.ok(line.length <= 262, `${line.length}: ${line}`));
    }
    const all = (slot: (typeof slots)[number]) => days.map((date) => guidedPrayer({ text: "x", category: category as CategoryId, slot, date }));
    slots.forEach((slot) => assert.equal(new Set(all(slot).map((p) => p.spoken.join())).size, 64));
    days.forEach((_, d) => assert.equal(new Set(slots.map((s) => all(s)[d].title)).size, 3));
  }
});

test("the voice never needs the request, and everything it reads is recorded", () => {
  const p = guidedPrayer({ text: "Rent for January", category: "provision", slot: "morning", date: "2026-12-24" });
  assert.ok(p.shown.join().includes("Rent for January.") && !p.spoken.join().includes("Rent"));
  assert.equal(p.shown.length, p.spoken.length);
  const lines = voiceLines();
  assert.equal(new Set(lines.map(clipId)).size, lines.length);
  const missing = lines.filter((line) => !existsSync(new URL(`../../public/voice/${clipId(line)}.mp3`, import.meta.url)));
  assert.deepEqual(missing, [], "run: python3 scripts/voice.py");
});

test("long requests spread over pages without losing a word", () => {
  const ask = "Please help me with this one thing. ".repeat(20).trim();
  const pages = pagesOf(["Father.", ask, "Amen."]);
  assert.equal(pages.map((p) => p.text).join(" ").replace(/\s+/g, " "), `Father. ${ask} Amen.`);
  assert.ok(pages.every((p) => p.text.length <= 262));
});
