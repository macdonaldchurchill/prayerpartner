import assert from "node:assert/strict";
import { test } from "node:test";
import { praiseFor } from "./prayers.ts";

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
