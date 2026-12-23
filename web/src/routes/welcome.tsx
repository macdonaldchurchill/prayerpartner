import { useEffect, useState } from "react";
import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { SheepScene, SheepStill } from "@/components/sheep-scene";
import { Btn } from "@/components/ui";
import { goalPatch } from "@/lib/flock";
import { haptic } from "@/lib/haptics";
import { usePrayer } from "@/lib/store";

export const Route = createFileRoute("/welcome")({ component: Welcome });

const GOALS = [
  { id: "quiet" as const, count: "1", label: "Once a day", note: "Morning" },
  { id: "ordinary" as const, count: "2", label: "Morning and night", note: "Begin and end with God" },
  { id: "full" as const, count: "3", label: "Three times", note: "Morning, afternoon, night" },
];

function Welcome() {
  const navigate = useNavigate();
  const patchSettings = usePrayer((s) => s.patchSettings);
  const [step, setStep] = useState(0);
  const [goal, setGoal] = useState<"quiet" | "ordinary" | "full">("full");

  // The first screen shows the whole idea without words: it fills, it rains, it hops.
  const [demo, setDemo] = useState(0);
  useEffect(() => {
    if (step !== 0) return;
    const steps = [0, 34, 67, 100];
    const wait = [900, 1700, 1700, 6500];
    let i = 0;
    let id = 0;
    const go = () => {
      setDemo(steps[i]);
      id = window.setTimeout(go, wait[i]);
      i = (i + 1) % steps.length;
    };
    go();
    return () => window.clearTimeout(id);
  }, [step]);

  const finish = (remind: boolean) => {
    haptic("success");
    if (remind && typeof Notification !== "undefined") {
      void Notification.requestPermission().catch(() => undefined);
    }
    patchSettings({ ...goalPatch(goal), onboarded: true });
    void navigate({ to: "/request", search: { next: "morning" } });
  };

  return (
    <main className="flex h-full flex-col px-5 pb-6 pt-6">
      {step === 0 && (
        <>
          <p className="text-center text-sm text-muted">Prayer Partner</p>
          <h1 className="mt-2 text-balance text-center text-2xl font-medium">Pray, and watch your sheep fill</h1>
          <div className="-mx-5 min-h-0 flex-1 py-2">
            <SheepScene percent={demo} />
          </div>
          <p className="mb-4 text-center text-sm text-muted">When it is full, it rains.</p>
          <Btn
            className="h-14 w-full text-base"
            onClick={() => {
              haptic("tap");
              setStep(1);
            }}
          >
            Get started
          </Btn>
        </>
      )}
      {step === 1 && (
        <>
          <div className="flex items-center justify-between">
            <p className="text-sm text-muted">Your prayer goal</p>
            <button type="button" className="h-11 px-2 text-sm text-muted" onClick={() => finish(false)}>
              Skip
            </button>
          </div>
          <p className="mt-6 text-center text-6xl font-medium text-water">{GOALS.find((item) => item.id === goal)?.count}</p>
          <p className="mt-1 text-center text-sm text-muted">prayers a day</p>
          <div className="mt-6 flex flex-col gap-2">
            {GOALS.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  haptic("select");
                  setGoal(item.id);
                }}
                className={
                  goal === item.id
                    ? "press flex h-16 items-center justify-between bg-primary px-4 text-left text-on-primary"
                    : "press flex h-16 items-center justify-between bg-cloud px-4 text-left ring-1 ring-line"
                }
              >
                <span>
                  <span className="block text-sm">{item.label}</span>
                  <span className="block text-xs opacity-80">{item.note}</span>
                </span>
                <span className="text-lg">{item.count}</span>
              </button>
            ))}
          </div>
          <div className="mt-auto pt-4">
            <Btn
              className="h-14 w-full text-base"
              onClick={() => {
                haptic("tap");
                setStep(2);
              }}
            >
              Done
            </Btn>
          </div>
        </>
      )}
      {step === 2 && (
        <>
          <div className="flex justify-end">
            <button type="button" className="h-11 px-2 text-sm text-muted" onClick={() => finish(false)}>
              Skip
            </button>
          </div>
          <h1 className="mt-4 text-center text-2xl font-medium">Reminders</h1>
          <p className="mt-2 text-center text-sm leading-relaxed text-muted">A quiet nudge while the app is open.</p>
          <div className="mx-auto mt-8 w-full max-w-xs bg-cloud p-4 shadow-card ring-1 ring-line">
            <p className="text-sm font-medium">Time to pray</p>
            <p className="mt-1 text-sm text-muted">Your sheep is waiting.</p>
          </div>
          <div className="mx-auto min-h-0 w-64 flex-1 py-6">
            <SheepStill percent={34} />
          </div>
          <Btn className="h-14 w-full text-base" onClick={() => finish(true)}>
            Remind me to pray
          </Btn>
        </>
      )}
    </main>
  );
}
