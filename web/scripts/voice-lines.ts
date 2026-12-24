import { book, CARRYING, closes, openers } from "../src/lib/prayer-book.ts";
import { hymns, psalms } from "../src/lib/prayers.ts";
import { library, slotVerse } from "../src/lib/scripture.ts";
import { clipId, readingLine } from "../src/lib/voice.ts";

/** Everything the voice can be asked to read. */
export function voiceLines() {
  const passages = [...Object.values(library), ...Object.values(slotVerse)].flatMap((p) => [p.web, p.brenton]);
  return [
    ...new Set([
      CARRYING,
      ...Object.values(openers).flat(),
      ...Object.values(closes).flat(),
      ...Object.values(book).flat().flatMap((p) => p.lines),
      ...passages.map((p) => readingLine(p.ref, p.text)),
      ...[...psalms, ...hymns].map((p) => readingLine(p.kicker, p.text)),
    ]),
  ];
}

if (process.argv.includes("--print")) console.log(JSON.stringify({ room: CARRYING, lines: voiceLines().map((text) => ({ id: clipId(text), text })) }));
