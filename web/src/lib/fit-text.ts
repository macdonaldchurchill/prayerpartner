import { inRem, isWide } from "@/lib/layout";
import { pagesOf, type Page } from "@/lib/prayers";

/** How every word read while praying looks, in all six steps. The page and the ruler below must use the same. */
export const WORDS = "words-even whitespace-pre-line text-sm leading-relaxed";

/** Ties the last words of a paragraph together, so a line never holds one word alone. */
export const tidy = (text: string) =>
  text.replace(/ (\S+) (\S+)$/, (_, a: string, b: string) => (a.length + b.length < 8 ? `\u00a0${a}\u00a0${b}` : ` ${a}\u00a0${b}`));

/** Upright, the painting always keeps close to a third of the page, so words and picture share it fairly. */
const PICTURE = { tablet: 0.33, phone: 0.3, smallPhone: 0.24 };
/** The title, the bar of steps, the heading and the button. */
const REST = 190;

/** How tall the words may be. Beside a painting they have the whole height. */
function roomFor(extra: number) {
  const h = window.innerHeight;
  if (isWide()) return h - inRem(210 + extra);
  return h * (1 - (h < 600 ? PICTURE.smallPhone : h < 860 ? PICTURE.phone : PICTURE.tablet)) - inRem(REST + extra);
}

/** A ruler for the words. It measures real text, so it is right on every screen and with every text size a person has chosen. */
function ruler() {
  const width = isWide() ? document.documentElement.clientWidth / 2 - inRem(64) : document.documentElement.clientWidth - inRem(40);
  const box = document.createElement("div");
  box.className = WORDS;
  box.style.cssText = `position:absolute;visibility:hidden;width:${width}px`;
  document.body.append(box);
  const known = new Map<string, number>();
  const tall = (text: string) => {
    const seen = known.get(text);
    if (seen !== undefined) return seen;
    box.replaceChildren(
      ...text.split("\n\n").map((words, i) => {
        const p = document.createElement("p");
        if (i) p.style.marginTop = "0.75rem";
        p.textContent = tidy(words);
        return p;
      }),
    );
    known.set(text, box.offsetHeight);
    return box.offsetHeight;
  };
  return { tall, done: () => box.remove() };
}

/** Turns words into pages: as few as possible, and evenly filled, so no page is left with a line or two. */
export function pagesFor(parts: string[], extra = 0): Page[] {
  const { tall, done } = ruler();
  const at = (room: number) => pagesOf(parts, (text) => tall(text) <= room);
  let high = roomFor(extra);
  let best = at(high);
  // The lowest height that still needs no more pages is the one that fills them evenly
  for (let low = high * 0.3; best.length > 1 && high - low > 4; ) {
    const middle = (low + high) / 2;
    const next = at(middle);
    if (next.length > best.length) low = middle;
    else [best, high] = [next, middle];
  }
  done();
  return best;
}
