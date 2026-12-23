import type { CategoryId, SessionSlot } from "./types.ts";
import { categoryLabel } from "./types.ts";

function hash(s: string) {
  let h = 0;
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;
  return h;
}

const openers: Record<SessionSlot, string[]> = {
  morning: [
    "Father, before this day gathers speed, I sit with You.",
    "Lord, thank You for morning light. I come as I am.",
    "God, I start this day with one honest prayer.",
  ],
  afternoon: [
    "Lord, in the middle of this day I turn toward You.",
    "Father, the day is already moving. I pause with You.",
    "God, I bring You what this afternoon is holding.",
  ],
  night: [
    "Father, the day is quieting. I end it with You.",
    "Lord, before I sleep I place this in Your hands.",
    "God, thank You for staying near through the day.",
  ],
};

const focus: Record<CategoryId, string> = {
  provision: "Meet what I need for work and for daily bread, and teach me to trust You with enough.",
  health: "Be near the body, the mind, and the healing that I cannot manage myself.",
  family: "Hold the people I love. Soften what is strained, and keep us in kindness.",
  guidance: "Make the next step clear enough. I do not need the whole map yet.",
  peace: "Settle the fear that keeps circling. Guard my heart with Your peace.",
  salvation: "Draw this person I love with Your kindness. I cannot change a heart. You can.",
  breakthrough: "I am still waiting. Keep me steady, and do not let waiting become bitterness.",
  other: "You already understand this better than my words. Receive it with kindness.",
};

const closes: Record<SessionSlot, string[]> = {
  morning: [
    "Go with me into the ordinary hours. I trust You with this. Amen.",
    "Let me walk the next hour without carrying it alone. Amen.",
  ],
  afternoon: [
    "Stay with me through the rest of this day. Amen.",
    "I leave the outcome with You and return to what is in front of me. Amen.",
  ],
  night: [
    "I lay this down. Watch over me as I rest. Amen.",
    "Keep what I cannot fix through the night. Amen.",
  ],
};

export function guidedPrayer(input: {
  text: string;
  category: CategoryId;
  slot: SessionSlot;
  date: string;
}) {
  const h = hash(`${input.text}|${input.date}|${input.slot}`);
  const ask = input.text.trim();
  const opener = openers[input.slot][h % openers[input.slot].length];
  const close = closes[input.slot][h % closes[input.slot].length];
  return [
    opener,
    `I am praying about ${categoryLabel(input.category).toLowerCase()}. You see what I am carrying: ${/[.!?…]$/.test(ask) ? ask : `${ask}.`}`,
    focus[input.category],
    close,
  ].join("\n\n");
}

export type PraiseReading = { kicker: string; text: string };

const psalms: PraiseReading[] = [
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

const hymns: PraiseReading[] = [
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

export function pagesOf(text: string, max = 260) {
  const parts = text
    .split(/\n\n+/)
    .flatMap((paragraph) => {
      const trimmed = paragraph.trim();
      if (trimmed.length <= max) return trimmed ? [trimmed] : [];
      const sentences = trimmed.split(/(?<=[.!?])\s+/);
      return sentences.length ? sentences : [trimmed];
    })
    .map((part) => part.trim())
    .filter(Boolean);
  const pages: string[] = [];
  let buf = "";
  for (const part of parts) {
    const next = buf ? `${buf}\n\n${part}` : part;
    if (next.length > max && buf) {
      pages.push(buf);
      buf = part;
    } else {
      buf = next;
    }
  }
  if (buf) pages.push(buf);
  return pages.length ? pages : [text];
}
