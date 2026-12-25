import assert from "node:assert/strict";
import { test } from "node:test";
import { measure } from "./layout.ts";

test("every screen gets a layout that fits it", () => {
  assert.deepEqual(measure(390, 800), { wide: false, rem: 16 });
  assert.equal(measure(600, 895).wide, false);
  assert.ok(measure(600, 895).rem > 16 && measure(1024, 1366).rem > measure(768, 1024).rem);
  assert.ok(measure(960, 552).wide && measure(1440, 900).wide && measure(1920, 1080).rem <= 26);
});
