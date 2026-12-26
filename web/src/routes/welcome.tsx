import { useEffect, useRef, useState } from "react";
import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { Logo } from "@/components/logo";
import { Scene } from "@/components/scene";
import { SheepStill } from "@/components/sheep-scene";
import { Btn } from "@/components/ui";
import { goalPatch } from "@/lib/flock";
import { haptic } from "@/lib/haptics";
import { useWide } from "@/lib/layout";
import { native } from "@/lib/native";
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
  const wide = useWide();
  const verse = useRef<HTMLParagraphElement>(null);
  const [step, setStep] = useState(0);
  const [goal, setGoal] = useState<"quiet" | "ordinary" | "full">("full");

  // The first screen shows the whole idea without words: it fills, it rains, it hops.
  const [demo, setDemo] = useState(0);
  useEffect(() => {
    if (step !== 0) return;
    const steps = [0, 34, 67, 100];
    const wait = [1400, 2000, 2000, 7000];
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
    if (remind && native) native.askReminders();
    else if (remind && typeof Notification !== "undefined") {
      void Notification.requestPermission().catch(() => undefined);
    }
    patchSettings({ ...goalPatch(goal), onboarded: true });
    void navigate({ to: "/request", search: { next: "morning" } });
  };

  return (
    <main className="split flex h-full flex-col px-5 pb-6 pt-6">
      {wide && step > 0 ? <Scene id={step === 1 ? "morning" : "listen"} className="art" /> : null}
      {step === 0 && (
        <>
          <div className="relative -mx-5 -mt-6 min-h-0 flex-1 wide:absolute wide:inset-0 wide:m-0">
            <Scene id="splash" percent={demo} under={verse} className="art h-full" />
            <div className="sky-veil words absolute inset-x-0 top-0 px-6 pb-8 pt-6 tiny:pt-4 text-center text-white">
              <Logo className="mx-auto h-14 w-14 tiny:h-10 tiny:w-10" />
              <h1 className="mt-3 tiny:mt-2 text-balance text-[1.375rem] tiny:text-lg font-medium leading-snug">
                When the clouds be full of rain, they empty themselves upon the earth.
              </h1>
              <p ref={verse} className="mt-1 text-sm">Ecclesiastes 11:3</p>
            </div>
          </div>
          <Btn
            className="mt-5 h-14 w-full text-base wide:absolute wide:bottom-8 wide:left-[calc(50%+3rem)] wide:right-12 wide:w-auto wide:bg-white wide:text-[#012c6f]"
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
          <div className="relative flex h-11 items-center justify-center">
            <p className="text-sm text-muted">Your prayer goal</p>
            <button type="button" className="absolute right-0 h-11 px-2 text-sm text-muted" onClick={() => finish(false)}>
              Skip
            </button>
          </div>
          <p className="mt-6 wide:short:mt-0 text-center text-6xl font-medium text-water">{GOALS.find((item) => item.id === goal)?.count}</p>
          <p className="mt-1 text-center text-sm text-muted">prayers a day</p>
          <div className="mt-6 wide:short:mt-3 flex flex-col gap-2">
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
                    ? "press flex h-16 wide:short:h-13 items-center justify-between bg-primary px-4 text-left text-on-primary"
                    : "press flex h-16 wide:short:h-13 items-center justify-between bg-cloud px-4 text-left ring-1 ring-line"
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
          <div className="mt-auto pt-4 wide:mt-4">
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
          <p className="mt-2 text-center text-sm leading-relaxed text-muted">{native ? "Your phone will ring when it is time to pray, even when the app is closed." : "A quiet nudge while the app is open."}</p>
          <div className="mx-auto mt-8 w-full max-w-xs bg-cloud p-4 shadow-card ring-1 ring-line">
            <p className="text-center text-sm font-medium">Time to pray</p>
            <p className="mt-1 text-center text-sm text-muted">Your Shepherd is waiting for you.</p>
          </div>
          <div className="mx-auto min-h-0 w-64 flex-1 py-6 wide:h-8 wide:flex-none wide:invisible">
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
