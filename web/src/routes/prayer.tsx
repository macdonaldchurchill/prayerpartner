import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { Check } from "lucide-react";
import { ArtSlot } from "@/components/art-slot";
import { enabledSlots, isKept, localDate } from "@/lib/dates";
import { haptic } from "@/lib/haptics";
import { slotTime } from "@/lib/reminders";
import { usePrayer } from "@/lib/store";
import { SLOT_LABEL, type SessionSlot } from "@/lib/types";

export const Route = createFileRoute("/prayer")({ component: PrayerHome });

const scene: Record<SessionSlot, "morning" | "afternoon" | "night"> = {
  morning: "morning",
  afternoon: "afternoon",
  night: "night",
};

function PrayerHome() {
  const navigate = useNavigate();
  const request = usePrayer((s) => s.request);
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const today = localDate();

  const open = (slot: SessionSlot) => {
    haptic("tap");
    if (!request) void navigate({ to: "/request", search: { next: slot } });
    else void navigate({ to: "/session", search: { slot } });
  };

  return (
    <main className="flex h-full flex-col px-5 pt-5">
      <h1 className="text-xl font-medium">Today</h1>
      <ArtSlot id="prayer-art" scene="praying" className="mt-3 min-h-28 flex-1" />
      <div className="mt-3 grid shrink-0 gap-2 pb-3">
        {enabledSlots(settings).map((slot) => {
          const kept = isKept(completions, today, slot);
          return (
            <button
              key={slot}
              type="button"
              onClick={() => open(slot)}
              className="press flex h-16 items-center gap-3 bg-cloud px-3 text-left shadow-card ring-1 ring-line"
            >
              <ArtSlot id={`prayer-${slot}`} scene={scene[slot]} className="h-12 w-12 shrink-0" />
              <span className="min-w-0 flex-1">
                <span className="block text-sm font-medium">{SLOT_LABEL[slot]}</span>
                <span className="mt-1 block text-sm text-muted">{kept ? "Prayed" : slotTime(settings, slot)}</span>
              </span>
              <span className="pr-1 text-sm font-medium text-accent">
                {kept ? <Check className="size-5" aria-label="Prayed" /> : "Begin"}
              </span>
            </button>
          );
        })}
      </div>
    </main>
  );
}
