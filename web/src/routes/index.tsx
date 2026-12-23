import { createFileRoute, Link, useNavigate } from "@tanstack/react-router";
import { ArrowRight, Check, Pencil } from "lucide-react";
import { SheepScene, SheepStill } from "@/components/sheep-scene";
import { StreakBadge } from "@/components/streak";
import { Btn } from "@/components/ui";
import { enabledSlots, goalPercent, isKept, localDate, nextOpenSlot } from "@/lib/dates";
import { haptic } from "@/lib/haptics";
import { slotTime } from "@/lib/reminders";
import { usePrayer } from "@/lib/store";
import { SLOT_LABEL } from "@/lib/types";
import { cn } from "@/lib/cn";

export const Route = createFileRoute("/")({ component: Home });

function Home() {
  const navigate = useNavigate();
  const request = usePrayer((s) => s.request);
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const today = localDate();
  const slots = enabledSlots(settings);
  const percent = goalPercent(completions, today, slots);
  const kept = slots.filter((slot) => isKept(completions, today, slot)).length;
  const open = nextOpenSlot(completions, today, slots);
  const done = kept === slots.length;

  const begin = () => {
    haptic("tap");
    if (!request) void navigate({ to: "/request", search: { next: open } });
    else void navigate({ to: "/session", search: { slot: open } });
  };

  return (
    <main className="flex h-full flex-col px-5 pb-3 pt-4">
      <header className="flex items-center justify-between">
        <Link to="/history" aria-label="Prayer streak" className="press">
          <StreakBadge percent={percent} />
        </Link>
        <Link to="/flock" aria-label="Your flock" className="press block h-12 w-12 bg-cloud p-1 ring-1 ring-line">
          <SheepStill sheep={settings.activeSheep} />
        </Link>
      </header>
      <div className="-mt-3 text-center">
        <p className="text-5xl font-medium leading-none text-water">
          {kept} of {slots.length}
        </p>
        <p className="mt-2 text-sm text-muted">{done ? "Your sheep is full of rain" : `Prayers today · ${percent}% full`}</p>
      </div>
      <div className="-mx-5 min-h-0 flex-1">
        <SheepScene percent={percent} sheep={settings.activeSheep} onTap={() => haptic("select")} />
      </div>
      <div className="mt-2 grid gap-1.5" style={{ gridTemplateColumns: `repeat(${slots.length}, 1fr)` }}>
        {slots.map((slot) => {
          const has = isKept(completions, today, slot);
          return (
            <div key={slot} className={cn("flex h-9 items-center justify-center gap-1.5 text-xs", has ? "bg-water-soft text-water" : "bg-cloud text-muted ring-1 ring-line")}>
              {has ? <Check className="size-3.5" strokeWidth={2.5} aria-label="Prayed" /> : null}
              {has ? SLOT_LABEL[slot] : `${SLOT_LABEL[slot]} ${slotTime(settings, slot)}`}
            </div>
          );
        })}
      </div>
      {request ? (
        <Link to="/request" className="press mt-2 flex h-11 items-center gap-2 bg-cloud px-3 text-sm ring-1 ring-line">
          <span className="min-w-0 flex-1 truncate">{request.text}</span>
          <Pencil className="size-4 shrink-0 text-muted" aria-label="Change prayer request" />
        </Link>
      ) : null}
      <Btn className="mt-2 h-14 w-full justify-between text-base" onClick={done ? () => void navigate({ to: "/reward", search: { slot: open } }) : begin}>
        {done ? "Celebrate today" : `Begin ${SLOT_LABEL[open].toLowerCase()} prayer`}
        <ArrowRight className="size-5" aria-hidden="true" />
      </Btn>
    </main>
  );
}
