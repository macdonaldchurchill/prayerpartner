import { inRem, isWide } from "@/lib/layout";

/** How the words of a prayer look. The page and the ruler below must use the same. */
export const WORDS = "text-base leading-relaxed";

/**
 * A ruler for the prayer: tells whether some words fit in their half of the page. The painting gets what is left.
 * It measures real text, so it is right on every screen and with every text size a person has chosen.
 */
export function wordsFit(extra = 0) {
  const wide = isWide();
  const width = wide ? document.documentElement.clientWidth / 2 - inRem(64) : document.documentElement.clientWidth - inRem(40);
  const height = (wide ? window.innerHeight - inRem(210) : window.innerHeight * 0.5 - inRem(24)) - inRem(extra);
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
