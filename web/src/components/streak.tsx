import { enabledSlots, prayerStreak } from "@/lib/dates";
import { usePrayer } from "@/lib/store";

/** Day streak in a circle, with today's progress drawn around the edge. */
export function StreakBadge({ percent, large = false }: { percent: number; large?: boolean }) {
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const streak = prayerStreak(completions, enabledSlots(settings));
  return (
    <span className={large ? "relative grid h-20 w-20 place-items-center" : "relative grid h-12 w-12 place-items-center"}>
      <svg viewBox="0 0 48 48" className="absolute inset-0 h-full w-full" aria-hidden="true">
        <circle cx="24" cy="24" r="22" fill="var(--color-cloud)" stroke="var(--color-line)" strokeWidth="4" />
        <path
          d="M24 2a22 22 0 1 1 0 44a22 22 0 1 1 0-44"
          fill="none"
          stroke="var(--color-primary)"
          strokeWidth="4"
          pathLength={100}
          strokeDasharray={`${percent} 100`}
          style={{ transition: "stroke-dasharray 700ms cubic-bezier(0.23,1,0.32,1)" }}
        />
      </svg>
      <span className="relative text-center leading-none">
        <span className={large ? "block text-2xl font-medium" : "block text-base font-medium"}>{streak}</span>
        {large ? <span className="mt-1 block text-[0.6875rem] text-muted">{streak === 1 ? "day" : "days"}</span> : null}
      </span>
    </span>
  );
}
