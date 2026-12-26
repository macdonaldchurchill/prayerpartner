import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { X } from "lucide-react";
import { SheepStill } from "@/components/sheep-scene";
import { enabledSlots } from "@/lib/dates";
import { FLOCK, flockStats, nextSheep, ownedIds, sheepById } from "@/lib/flock";
import { haptic } from "@/lib/haptics";
import { usePrayer } from "@/lib/store";
import { cn } from "@/lib/cn";

export const Route = createFileRoute("/flock")({ component: Flock });

function Flock() {
  const navigate = useNavigate();
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const patchSettings = usePrayer((s) => s.patchSettings);
  const stats = flockStats(completions, enabledSlots(settings));
  const owned = ownedIds(stats, settings.earned);
  const active = sheepById(settings.activeSheep);
  const next = nextSheep(stats, settings.earned);

  return (
    <main className="flex h-full flex-col px-5 pb-3 pt-4">
      <header className="flex items-center gap-3">
        <div className="h-20 w-20 shrink-0 overflow-hidden rounded-full bg-water-soft p-3">
          <SheepStill sheep={active.id} />
        </div>
        <div className="min-w-0 flex-1">
          <h1 className="text-lg font-medium leading-tight">{active.name}</h1>
          <p className="mt-0.5 text-sm text-water">
            {owned.length} of {FLOCK.length} in your flock
          </p>
        </div>
        <button type="button" aria-label="Close" onClick={() => void navigate({ to: "/" })} className="press grid h-11 w-11 place-items-center bg-cloud ring-1 ring-line">
          <X className="size-5" />
        </button>
      </header>
      {next ? (
        <div className="mt-3 bg-cloud p-3 ring-1 ring-line">
          <p className="flex justify-between text-sm">
            <span>Next: {next.hint}</span>
            <span className="tabular-nums text-muted">
              {Math.min(stats[next.measure], next.need)}/{next.need}
            </span>
          </p>
          <div className="mt-2 h-1.5 bg-line">
            <div className="h-full bg-primary" style={{ width: `${(stats[next.measure] / next.need) * 100}%` }} />
          </div>
        </div>
      ) : null}
      <div className="mt-3 grid min-h-0 flex-1 grid-cols-3 grid-rows-4 gap-2 wide:grid-cols-6 wide:grid-rows-2">
        {FLOCK.map((sheep) => {
          const open = owned.includes(sheep.id);
          const selected = sheep.id === active.id;
          return (
            <button
              key={sheep.id}
              type="button"
              disabled={!open}
              aria-pressed={selected}
              onClick={() => {
                haptic("select");
                patchSettings({ activeSheep: sheep.id });
              }}
              className={cn("press flex min-h-0 flex-col items-center bg-cloud px-1 pb-1.5 pt-1 ring-1 ring-line", selected && "bg-water-soft ring-2 ring-primary")}
            >
              <span className="min-h-0 w-full flex-1">
                <SheepStill sheep={sheep.id} locked={!open} />
              </span>
              <span className={cn("mt-1 text-center text-balance text-[0.6875rem] leading-tight", !open && "text-muted")}>{open ? sheep.name : sheep.hint}</span>
            </button>
          );
        })}
      </div>
    </main>
  );
}
