import { createFileRoute, Link } from "@tanstack/react-router";
import { Scene } from "@/components/scene";
import { SheepStill } from "@/components/sheep-scene";
import { enabledSlots, goalPercent, lastDays, localDate, shortDay } from "@/lib/dates";
import { flockStats, nextSheep } from "@/lib/flock";
import { usePrayer } from "@/lib/store";
import { cn } from "@/lib/cn";

export const Route = createFileRoute("/journey")({ component: Journey });

function Journey() {
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const slots = enabledSlots(settings);
  const stats = flockStats(completions, slots);
  const next = nextSheep(stats, settings.earned);
  const today = localDate();
  const totals = [
    [stats.prayers, "prayers"],
    [stats.bestStreak, "best streak"],
    [stats.fullDays, "full days"],
  ] as const;

  return (
    <main className="split flex h-full flex-col px-5 pb-3 pt-5">
      <h1 className="text-center text-xl font-medium">Journey</h1>
      <Scene id="journey" className="art -mx-5 mt-3 min-h-28 flex-1" />
      <div className="mt-3 grid grid-cols-3 gap-2">
        {totals.map(([n, name]) => (
          <div key={name} className="bg-cloud py-3 text-center ring-1 ring-line">
            <p className="text-2xl font-medium leading-none text-water">{n}</p>
            <p className="mt-1.5 text-xs text-muted">{name}</p>
          </div>
        ))}
      </div>
      <p className="mt-4 text-center text-sm font-medium">Last 7 days</p>
      <div className="mt-2 grid shrink-0 grid-cols-7 gap-1">
        {lastDays(7).map((date) => {
          const value = goalPercent(completions, date, slots);
          return (
            <div key={date} className={cn("flex flex-col items-center bg-cloud pb-1.5 pt-1 ring-1 ring-line", date === today && "ring-2 ring-primary")}>
              <div className="h-12 w-full">
                <SheepStill percent={value} sheep={settings.activeSheep} />
              </div>
              <span className="mt-1 text-[0.6875rem] text-muted">{shortDay(date)}</span>
            </div>
          );
        })}
      </div>
      {next ? (
        <Link to="/flock" className="press mt-3 flex h-14 shrink-0 items-center gap-3 bg-water-soft px-2">
          <span className="h-11 w-11">
            <SheepStill sheep={next.id} locked />
          </span>
          <span className="flex-1 text-sm">Next sheep: {next.hint}</span>
          <span className="pr-2 text-sm tabular-nums text-water">
            {stats[next.measure]}/{next.need}
          </span>
        </Link>
      ) : null}
    </main>
  );
}
