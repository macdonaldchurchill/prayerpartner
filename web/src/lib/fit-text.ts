import { inRem, isWide } from "@/lib/layout";
import { pagesOf, type Page } from "@/lib/prayers";

/** How every word read while praying looks, in all six steps. The page and the ruler below must use the same. */
export const WORDS = "whitespace-pre-line text-sm leading-relaxed";

/**
 * A ruler for the words: tells whether some of them fit in `share` of the page. The painting gets what is left.
 * It measures real text, so it is right on every screen and with every text size a person has chosen.
 */
function wordsFit(extra: number, share: number) {
  const wide = isWide();
  const width = wide ? document.documentElement.clientWidth / 2 - inRem(64) : document.documentElement.clientWidth - inRem(40);
  // Beside a painting the words have the whole height. Above one, it always keeps at least a small strip.
  const room = window.innerHeight - inRem(wide ? 210 : 300);
  const height = (wide ? room * share : Math.min(room, window.innerHeight * share - inRem(24))) - inRem(extra);
  return (text: string) => {
    const box = document.createElement("div");
    box.className = WORDS;
    box.style.cssText = `position:absolute;visibility:hidden;width:${width}px`;
    text.split("\n\n").forEach((words, i) => {
      const p = document.createElement("p");
      if (i) p.style.marginTop = "0.75rem";
      p.textContent = words;
      box.append(p);
    });
    document.body.append(box);
    const tall = box.offsetHeight;
    box.remove();
    return tall <= height;
  };
}

/** Turns words into pages: as few as possible, and evenly filled, so no page is left with a line or two. */
export function pagesFor(parts: string[], extra = 0): Page[] {
  const at = (share: number) => pagesOf(parts, wordsFit(extra, share));
  const wide = isWide();
  let best = at(wide ? 1 : 0.5);
  for (const share of wide ? [] : [0.54, 0.58, 0.62]) {
    const next = at(share);
    if (next.length < best.length) {
      best = next;
      break;
    }
  }
  if (best.length === 1) return best;
  for (const share of wide ? [0.9, 0.8, 0.7, 0.6, 0.5] : [0.47, 0.44, 0.41, 0.38, 0.35, 0.32, 0.29]) {
    const next = at(share);
    if (next.length > best.length) break;
    best = next;
  }
  return best;
}
