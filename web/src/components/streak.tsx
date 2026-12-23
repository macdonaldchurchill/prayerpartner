import { enabledSlots, prayerStreak } from "@/lib/dates";
import { usePrayer } from "@/lib/store";

/** Day streak in a square, with today's progress drawn around the edge. */
export function StreakBadge({ percent, large = false }: { percent: number; large?: boolean }) {
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const streak = prayerStreak(completions, enabledSlots(settings));
  return (
    <span className={large ? "relative grid h-20 w-20 place-items-center" : "relative grid h-12 w-12 place-items-center"}>
      <svg viewBox="0 0 48 48" className="absolute inset-0 h-full w-full" aria-hidden="true">
        <rect x="2" y="2" width="44" height="44" fill="var(--color-cloud)" stroke="var(--color-line)" strokeWidth="4" />
        <path
          d="M24 2H46V46H2V2H24"
          fill="none"
          stroke="var(--color-primary)"
          strokeWidth="4"
          pathLength={100}
          strokeDasharray={`${percent} 100`}
          style={{ transition: "stroke-dasharray 700ms cubic-bezier(0.23,1,0.32,1)" }}
        />
      </svg>
      <span className="relative text-center leading-none">
        <span className={large ? "block text-3xl font-medium" : "block text-lg font-medium"}>{streak}</span>
        {large ? <span className="mt-1 block text-[11px] text-muted">day streak</span> : null}
      </span>
    </span>
  );
}
