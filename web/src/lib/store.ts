import { create } from "zustand";
import { enabledSlots, localDate } from "@/lib/dates";
import { idbGet, idbSet } from "@/lib/local-db";
import { flockStats, ownedIds } from "@/lib/flock";
import { forgetPrayers } from "@/lib/partner";
import { emptyRuntime } from "@/lib/reminders";
import type {
  Banner,
  CategoryId,
  Completion,
  ReminderRuntime,
  SessionSlot,
  Settings,
  Snapshot,
  StillState,
} from "@/lib/types";
import { defaultSettings } from "@/lib/types";

type Store = Snapshot & {
  ready: boolean;
  banner: Banner | null;
  hydrate: () => Promise<void>;
  saveRequest: (text: string, category: CategoryId) => void;
  completeSession: (slot: SessionSlot, testimony?: string) => boolean;
  patchSettings: (patch: Partial<Settings>) => void;
  setStill: (still: StillState | null) => void;
  setBanner: (banner: Banner | null) => void;
  noteFired: (slot: SessionSlot) => void;
  snooze: (slot: SessionSlot) => void;
  dismissToday: (slot: SessionSlot) => void;
  setActiveSlot: (slot: SessionSlot | null) => void;
  ensureToday: () => void;
  resetAll: () => void;
  importBackup: (data: unknown) => boolean;
};

function snapshotOf(state: Snapshot): Snapshot {
  return {
    request: state.request,
    completions: state.completions,
    settings: state.settings,
    runtime: state.runtime,
    still: state.still,
  };
}

let persistTimer = 0;
let dirty = false;

function schedulePersist(state: Snapshot) {
  if (typeof window === "undefined") return;
  dirty = true;
  window.clearTimeout(persistTimer);
  persistTimer = window.setTimeout(() => {
    void idbSet("snapshot", snapshotOf(state));
  }, 40);
}

function mergeSaved(saved: Partial<Snapshot> | undefined): Snapshot {
  const date = localDate();
  const settings: Settings = {
    ...defaultSettings,
    ...saved?.settings,
    onboarded: saved?.settings?.onboarded ?? Boolean(saved?.completions?.length),
  };
  // Sheep earned before this list existed are worked out once from the saved prayers.
  settings.earned = ownedIds(flockStats(saved?.completions ?? [], enabledSlots(settings)), settings.earned);
  // Older versions kept a longer "stillnessMin". It is left behind, so everyone starts from the shorter meditation.
  delete (settings as { stillnessMin?: number }).stillnessMin;
  const still = saved?.still && saved.still.remainingMs <= settings.meditationMin * 60000 ? saved.still : null;
  return {
    request: saved?.request ?? null,
    completions: saved?.completions ?? [],
    settings,
    runtime: saved?.runtime?.date === date ? saved.runtime : emptyRuntime(date),
    still,
  };
}

export const usePrayer = create<Store>((set, get) => ({
  ...mergeSaved(undefined),
  ready: false,
  banner: null,

  hydrate: async () => {
    if (get().ready) return;
    const saved = await idbGet<Partial<Snapshot>>("snapshot");
    if (get().ready) return;
    if (dirty) {
      set({ ready: true });
      schedulePersist(get());
      return;
    }
    set({ ...mergeSaved(saved), ready: true, banner: null });
  },

  saveRequest: (text, category) => {
    const now = new Date().toISOString();
    const prev = get().request;
    const request = {
      id: prev?.id ?? crypto.randomUUID(),
      text: text.trim(),
      category,
      createdAt: prev?.createdAt ?? now,
      updatedAt: now,
    };
    set({ request });
    schedulePersist(get());
  },

  completeSession: (slot, testimony) => {
    const date = localDate();
    const note = testimony?.trim();
    const existing = get().completions.find((c) => c.date === date && c.slot === slot);
    let completions: Completion[];
    let added = false;
    if (existing) {
      completions = get().completions.map((c) =>
        c.id === existing.id ? { ...c, testimony: note || c.testimony } : c,
      );
    } else {
      added = true;
      completions = [
        ...get().completions,
        {
          id: crypto.randomUUID(),
          date,
          slot,
          completedAt: new Date().toISOString(),
          requestId: get().request?.id ?? "",
          testimony: note || undefined,
        },
      ];
    }
    const runtime: ReminderRuntime = {
      ...get().runtime,
      activeSlot: null,
      dismissed: get().runtime.dismissed.includes(slot)
        ? get().runtime.dismissed
        : [...get().runtime.dismissed, slot],
    };
    const settings = get().settings;
    const earned = ownedIds(flockStats(completions, enabledSlots(settings)), settings.earned);
    set({ completions, runtime, banner: null, still: null, settings: { ...settings, earned } });
    schedulePersist(get());
    return added;
  },

  patchSettings: (patch) => {
    set({ settings: { ...get().settings, ...patch } });
    schedulePersist(get());
  },

  setStill: (still) => {
    set({ still });
    schedulePersist(get());
  },

  setBanner: (banner) => set({ banner }),

  noteFired: (slot) => {
    const date = localDate();
    const runtime = get().runtime.date === date ? get().runtime : emptyRuntime(date);
    const next: ReminderRuntime = {
      ...runtime,
      lastFired: { ...runtime.lastFired, [slot]: Date.now() },
      fireCount: { ...runtime.fireCount, [slot]: (runtime.fireCount[slot] ?? 0) + 1 },
      firedOnce: runtime.firedOnce.includes(slot) ? runtime.firedOnce : [...runtime.firedOnce, slot],
    };
    set({ runtime: next });
    schedulePersist(get());
  },

  snooze: (slot) => {
    const date = localDate();
    const runtime = get().runtime.date === date ? get().runtime : emptyRuntime(date);
    const wait = Math.max(10, get().settings.intervalMin) * 60 * 1000;
    set({
      banner: null,
      runtime: { ...runtime, snoozeUntil: { ...runtime.snoozeUntil, [slot]: Date.now() + wait } },
    });
    schedulePersist(get());
  },

  dismissToday: (slot) => {
    const date = localDate();
    const runtime = get().runtime.date === date ? get().runtime : emptyRuntime(date);
    set({
      banner: null,
      runtime: {
        ...runtime,
        dismissed: runtime.dismissed.includes(slot) ? runtime.dismissed : [...runtime.dismissed, slot],
      },
    });
    schedulePersist(get());
  },

  setActiveSlot: (slot) => {
    const date = localDate();
    const runtime = get().runtime.date === date ? get().runtime : emptyRuntime(date);
    set({ runtime: { ...runtime, date, activeSlot: slot } });
    schedulePersist(get());
  },

  ensureToday: () => {
    const date = localDate();
    if (get().runtime.date === date) return;
    set({ runtime: emptyRuntime(date), banner: null });
    schedulePersist(get());
  },

  resetAll: () => {
    const fresh = mergeSaved(undefined);
    void forgetPrayers();
    set({ ...fresh, ready: true, banner: null });
    schedulePersist(get());
  },

  importBackup: (data) => {
    if (!data || typeof data !== "object") return false;
    const saved = data as Partial<Snapshot>;
    const completions = Array.isArray(saved.completions) ? saved.completions : get().completions;
    const request = saved.request && typeof saved.request.text === "string" ? saved.request : get().request;
    const settings = { ...get().settings, ...(saved.settings ?? {}), onboarded: true };
    settings.earned = ownedIds(flockStats(completions, enabledSlots(settings)), Array.isArray(settings.earned) ? settings.earned : []);
    set({ completions, request, settings });
    schedulePersist(get());
    return true;
  },
}));
