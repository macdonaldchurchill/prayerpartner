export const SLOTS = ["morning", "afternoon", "night"] as const;
export type SessionSlot = (typeof SLOTS)[number];

export const CATEGORIES = [
  { id: "provision", label: "Provision and Work" },
  { id: "health", label: "Health and Healing" },
  { id: "family", label: "Family and Relationships" },
  { id: "guidance", label: "Guidance and Decisions" },
  { id: "peace", label: "Peace and Anxiety" },
  { id: "salvation", label: "Salvation of a Loved One" },
  { id: "breakthrough", label: "Breakthrough and Waiting" },
  { id: "other", label: "Other" },
] as const;

export type CategoryId = (typeof CATEGORIES)[number]["id"];

export type PrayerRequest = {
  id: string;
  text: string;
  category: CategoryId;
  createdAt: string;
  updatedAt: string;
};

export type Completion = {
  id: string;
  date: string;
  slot: SessionSlot;
  completedAt: string;
  requestId: string;
  testimony?: string;
};

export type Settings = {
  morningTime: string;
  afternoonTime: string;
  nightTime: string;
  morningOn: boolean;
  afternoonOn: boolean;
  nightOn: boolean;
  mode: "gentle" | "persistent" | "focus";
  intervalMin: 15 | 30 | 60;
  sound: boolean;
  vibrate: boolean;
  meditationMin: 3 | 5 | 10;
  bible: "web" | "brenton";
  haptics: boolean;
  narration: boolean;
  appearance: "sky" | "dusk";
  onboarded: boolean;
  activeSheep: string;
  /** Sheep already earned. Never shrinks. */
  earned: string[];
};

export type ReminderRuntime = {
  date: string;
  dismissed: SessionSlot[];
  snoozeUntil: Partial<Record<SessionSlot, number>>;
  lastFired: Partial<Record<SessionSlot, number>>;
  fireCount: Partial<Record<SessionSlot, number>>;
  firedOnce: SessionSlot[];
  activeSlot: SessionSlot | null;
};

export type StillState = {
  slot: SessionSlot;
  date: string;
  remainingMs: number;
  running: boolean;
  endsAt: number | null;
};

export type Snapshot = {
  request: PrayerRequest | null;
  completions: Completion[];
  settings: Settings;
  runtime: ReminderRuntime;
  still: StillState | null;
};

export type Banner = { slot: SessionSlot };

export const SLOT_LABEL: Record<SessionSlot, string> = {
  morning: "Morning",
  afternoon: "Afternoon",
  night: "Night",
};

export function categoryLabel(id: CategoryId) {
  return CATEGORIES.find((c) => c.id === id)?.label ?? "Other";
}

export const defaultSettings: Settings = {
  morningTime: "07:00",
  afternoonTime: "13:00",
  nightTime: "21:00",
  morningOn: true,
  afternoonOn: true,
  nightOn: true,
  mode: "persistent",
  intervalMin: 30,
  sound: true,
  vibrate: true,
  meditationMin: 3,
  bible: "web",
  haptics: true,
  narration: true,
  appearance: "sky",
  onboarded: false,
  activeSheep: "lamb",
  earned: ["lamb"],
};
