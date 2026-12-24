import type { CategoryId, SessionSlot } from "./types.ts";

export type Passage = {
  ref: string;
  text: string;
  reflection: string;
};

type Pair = { web: Passage; brenton: Passage };

export const library: Record<CategoryId, Pair> = {
  provision: {
    web: {
      ref: "Matthew 6:31–33",
      text: "Therefore don’t be anxious, saying, ‘What will we eat?’, ‘What will we drink?’ or, ‘With what will we be clothed?’ For the Gentiles seek after all these things; for your heavenly Father knows that you need all these things. But seek first God’s Kingdom and his righteousness; and all these things will be given to you as well.",
      reflection: "God knows what the day needs.",
    },
    brenton: {
      ref: "Psalm 22:1",
      text: "The Lord is my shepherd, and I shall want nothing.",
      reflection: "The Shepherd does not forget His own.",
    },
  },
  health: {
    web: {
      ref: "Matthew 11:28",
      text: "Come to me, all you who labor and are heavily burdened, and I will give you rest.",
      reflection: "Rest is something He gives, not something you earn.",
    },
    brenton: {
      ref: "Psalm 102:2–3",
      text: "Bless the Lord, O my soul, and forget not all his praises: who forgives all thy transgressions, who heals all thy diseases.",
      reflection: "Healing and mercy belong to Him.",
    },
  },
  family: {
    web: {
      ref: "Joshua 24:15",
      text: "But as for me and my house, we will serve Yahweh.",
      reflection: "A household can be held without being forced.",
    },
    brenton: {
      ref: "Psalm 132:1",
      text: "Behold, how good and how pleasant it is for brethren to dwell together.",
      reflection: "Peace at home is a gift worth asking for.",
    },
  },
  guidance: {
    web: {
      ref: "Proverbs 3:5–6",
      text: "Trust in Yahweh with all your heart, and don’t lean on your own understanding. In all your ways acknowledge him, and he will make your paths straight.",
      reflection: "You do not have to see the whole road.",
    },
    brenton: {
      ref: "Proverbs 3:5–6",
      text: "Trust in God with all thine heart; and be not exalted in thine own wisdom. In all thy ways acquaint thyself with her, that she may rightly direct thy paths.",
      reflection: "Ask, then take the next faithful step.",
    },
  },
  peace: {
    web: {
      ref: "Philippians 4:6–7",
      text: "In nothing be anxious, but in everything, by prayer and petition with thanksgiving, let your requests be made known to God. And the peace of God, which surpasses all understanding, will guard your hearts and your thoughts in Christ Jesus.",
      reflection: "Peace is a guard, not a mood you must manufacture.",
    },
    brenton: {
      ref: "Psalm 45:10",
      text: "Be still, and know that I am God: I will be exalted among the nations, I will be exalted in the earth.",
      reflection: "Stillness is how the heart remembers who God is.",
    },
  },
  salvation: {
    web: {
      ref: "John 3:16",
      text: "For God so loved the world, that he gave his one and only Son, that whoever believes in him should not perish, but have eternal life.",
      reflection: "Love, not pressure, is how God draws a person.",
    },
    brenton: {
      ref: "Ezekiel 36:26",
      text: "And I will give you a new heart, and will put a new spirit in you.",
      reflection: "A changed heart is His work.",
    },
  },
  breakthrough: {
    web: {
      ref: "Psalm 27:14",
      text: "Wait for Yahweh. Be strong, and let your heart take courage. Yes, wait for Yahweh.",
      reflection: "Waiting with God is not the same as being forgotten.",
    },
    brenton: {
      ref: "Psalm 26:14",
      text: "Wait on the Lord: be of good courage, and let thy heart be strengthened: yea wait on the Lord.",
      reflection: "Courage and waiting can live in the same prayer.",
    },
  },
  other: {
    web: {
      ref: "1 Peter 5:7",
      text: "Casting all your worries on him, because he cares for you.",
      reflection: "Nothing you carry is too ordinary for Him.",
    },
    brenton: {
      ref: "Psalm 54:22",
      text: "Cast thy care upon the Lord, and he shall sustain thee.",
      reflection: "You may set the weight down here.",
    },
  },
};

export const slotVerse: Record<SessionSlot, Pair> = {
  morning: {
    web: {
      ref: "Psalm 5:3",
      text: "Yahweh, in the morning you will hear my voice. In the morning I will lay my requests before you, and will watch expectantly.",
      reflection: "Morning is a good time to be honest.",
    },
    brenton: {
      ref: "Psalm 5:3",
      text: "In the morning thou shalt hear my voice: in the morning will I wait upon thee, and will look up.",
      reflection: "Begin by looking up.",
    },
  },
  afternoon: {
    web: {
      ref: "Psalm 121:1–2",
      text: "I will lift up my eyes to the hills. Where does my help come from? My help comes from Yahweh, who made heaven and earth.",
      reflection: "Help is nearer than the next hill.",
    },
    brenton: {
      ref: "Psalm 120:1–2",
      text: "I lifted up mine eyes to the mountains, whence my help shall come. My help shall come from the Lord, who made the heaven and the earth.",
      reflection: "The middle of the day can still be prayer.",
    },
  },
  night: {
    web: {
      ref: "Psalm 4:8",
      text: "In peace I will both lay myself down and sleep, for you, Yahweh alone, make me live in safety.",
      reflection: "Night prayer is allowed to be quiet.",
    },
    brenton: {
      ref: "Psalm 4:8",
      text: "I will both lie down and sleep in peace; for thou, Lord, only hast caused me to dwell securely.",
      reflection: "Lay the day down with Him.",
    },
  },
};

export function passageFor(
  category: CategoryId,
  slot: SessionSlot,
  bible: "web" | "brenton",
  date: string,
): Passage {
  const day = Number(date.slice(-2));
  const chosen = day % 2 === 0 ? library[category] : slotVerse[slot];
  return chosen[bible];
}
