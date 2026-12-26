// The prayers and readings for the Android app come from the same files the website uses.
// Run after changing prayer-book.ts or liturgy.ts: node --experimental-strip-types scripts/app-data.mjs   (--check only compares)
import { readFileSync, writeFileSync } from "node:fs";
import { book, CARRYING, closes, openers } from "../src/lib/prayer-book.ts";
import { hymnFor, psalmFor, speakFor, thanksFor, wordFor } from "../src/lib/liturgy.ts";
import { guidedPrayer } from "../src/lib/prayers.ts";
import { clipId } from "../src/lib/voice.ts";

// What the website chooses on each day. The app's own tests read this, so both always pray the same thing.
const choices = [];
for (let i = 0; i < 90; i++) {
  const date = new Date(Date.UTC(2026, 11, 20 + i)).toISOString().slice(0, 10);
  for (const slot of ["morning", "afternoon", "night"])
    for (const category of Object.keys(book)) {
      const p = guidedPrayer({ text: i % 2 ? "Rent for January" : "Will I pass?", category, slot, date });
      const word = wordFor(category, slot, date);
      const all = [p.title, ...p.shown, ...p.spoken, word.ref, word.text, word.intro ?? "", psalmFor(slot, date).text, hymnFor(slot, date)?.text ?? "", thanksFor(slot, date).text, speakFor(slot, date)];
      choices.push(`${date} ${slot} ${category} ${clipId(all.join("|"))}`);
    }
}
const files = {
  "main/assets/prayer-book.json": JSON.stringify({ carrying: CARRYING, openers, closes, book }, null, 1) + "\n",
  "test/resources/choices.txt": choices.join("\n") + "\n",
};
for (const [name, text] of Object.entries(files)) {
  const file = new URL(`../../mobile/src/${name}`, import.meta.url);
  if (!process.argv.includes("--check")) writeFileSync(file, text);
  else if (readFileSync(file, "utf8") !== text) throw new Error(`${name} is out of date. Run scripts/app-data.mjs`);
}
