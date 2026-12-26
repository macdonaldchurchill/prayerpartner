import { book, CARRYING, closes, openers } from "./prayer-book.ts";
import type { CategoryId, SessionSlot } from "./types.ts";

const SLOTS: SessionSlot[] = ["morning", "afternoon", "night"];

export type GuidedPrayer = {
  title: string;
  /** What is on the screen, one paragraph at a time. */
  shown: string[];
  /** What the voice reads for each paragraph. It never reads the request: the person says that part. */
  spoken: string[];
};

/** Three different prayers a day, and 64 days before a morning, afternoon or night is exactly the same again. */
export function guidedPrayer(input: { text: string; category: CategoryId; slot: SessionSlot; date: string; title?: string | null }): GuidedPrayer {
  const day = Math.floor(Date.parse(`${input.date}T00:00:00Z`) / 86400000) || 0;
  const prayers = book[input.category];
  const prayer = Object.values(book).flat().find((p) => p.title === input.title) ?? prayers[(day * 3 + SLOTS.indexOf(input.slot)) % prayers.length];
  const opener = openers[input.slot][(day + Math.floor(day / 4)) % 4];
  const close = closes[input.slot][(day + Math.floor(day / 16)) % 4];
  const ask = input.text.trim();
  const carrying = `${CARRYING} ${/[.!?…]$/.test(ask) ? ask : `${ask}.`}`;
  return {
    title: prayer.title,
    shown: [opener, carrying, ...prayer.lines, close],
    spoken: [opener, CARRYING, ...prayer.lines, close],
  };
}

/** Every prayer kept in the app, the ones about this need first. */
export const spareTitles = (category: CategoryId) => [...book[category], ...book.other].map((p) => p.title);

export type PraiseReading = { kicker: string; text: string };

export const psalms: PraiseReading[] = [
  {
    kicker: "Psalm 100",
    text: "Shout for joy to Yahweh, all you lands! Serve Yahweh with gladness. Come before his presence with singing. Know that Yahweh, he is God. It is he who has made us, and we are his. We are his people, and the sheep of his pasture. Enter into his gates with thanksgiving, and into his courts with praise. Give thanks to him, and bless his name. For Yahweh is good. His loving kindness endures forever, his faithfulness to all generations.",
  },
  {
    kicker: "Psalm 8:1–4",
    text: "Yahweh, our Lord, how majestic is your name in all the earth, who has set your glory above the heavens! From the lips of babes and infants you have established strength, because of your adversaries, that you might silence the enemy and the avenger. When I consider your heavens, the work of your fingers, the moon and the stars, which you have ordained; what is man, that you think of him? What is the son of man, that you care for him?",
  },
  {
    kicker: "Psalm 117",
    text: "Praise Yahweh, all you nations! Extol him, all you peoples! For his loving kindness is great toward us. Yahweh’s faithfulness endures forever. Praise Yah!",
  },
  {
    kicker: "Psalm 150",
    text: "Praise Yah! Praise God in his sanctuary! Praise him in his heavens for his acts of power! Praise him for his mighty acts! Praise him according to his excellent greatness! Praise him with the sounding of the trumpet! Praise him with harp and lyre! Praise him with tambourine and dancing! Praise him with stringed instruments and flute! Praise him with loud cymbals! Praise him with resounding cymbals! Let everything that has breath praise Yah! Praise Yah!",
  },
];

export const hymns: PraiseReading[] = [
  {
    kicker: "Holy, Holy, Holy",
    text: "Holy, holy, holy! Lord God Almighty! Early in the morning our song shall rise to Thee. Holy, holy, holy! merciful and mighty! God in three Persons, blessed Trinity! Holy, holy, holy! All the saints adore Thee, casting down their golden crowns around the glassy sea. Cherubim and seraphim falling down before Thee, which wert, and art, and evermore shalt be.",
  },
  {
    kicker: "Amazing Grace",
    text: "Amazing grace! how sweet the sound that saved a wretch like me! I once was lost, but now am found, was blind, but now I see. ’Twas grace that taught my heart to fear, and grace my fears relieved. How precious did that grace appear the hour I first believed!",
  },
];

export function praiseFor(slot: SessionSlot, date: string): PraiseReading {
  const day = Number(date.replaceAll("-", "")) || 0;
  const turn = day + (slot === "morning" ? 0 : slot === "afternoon" ? 1 : 2);
  // Step through each list by pairs. Using `turn` directly would only ever reach half of it.
  const list = turn % 2 === 0 ? psalms : hymns;
  return list[Math.floor(turn / 2) % list.length];
}

export type Page = { text: string; first: number };

/**
 * Puts as many paragraphs on each page as fit there. `first` is the paragraph a page begins with.
 * A paragraph is only broken, between sentences, when it is too long for a page of its own.
 */
export function pagesOf(paragraphs: string[], fits: (text: string) => boolean = (text) => text.length <= 262): Page[] {
  const pages: Page[] = [];
  paragraphs.forEach((paragraph, first) => {
    const parts = fits(paragraph) ? [paragraph] : paragraph.split(/(?<=[.!?])\s+/);
    parts.forEach((part, i) => {
      const last = pages[pages.length - 1];
      const joined = last && `${last.text}${i ? " " : "\n\n"}${part}`;
      if (joined && fits(joined)) last.text = joined;
      else pages.push({ text: part, first });
    });
  });
  return pages;
}
