import { useEffect, useRef, useState } from "react";
import { useRouterState } from "@tanstack/react-router";
import { Logo } from "@/components/logo";
import { Scene } from "@/components/scene";
import { cn } from "@/lib/cn";

let seen = false;

/** The shepherd greets people each time the app opens. A tap skips it. */
export function Splash() {
  const path = useRouterState({ select: (s) => s.location.pathname });
  const [phase, setPhase] = useState<"on" | "leaving" | "off">(() => (seen || path !== "/" ? "off" : "on"));
  const name = useRef<HTMLSpanElement>(null);
  useEffect(() => {
    seen = true;
    if (phase === "off") return;
    const id = window.setTimeout(() => setPhase(phase === "on" ? "leaving" : "off"), phase === "on" ? 2600 : 420);
    return () => window.clearTimeout(id);
  }, [phase]);
  if (phase === "off") return null;
  return (
    <button type="button" aria-label="Open Prayer Partner" onClick={() => setPhase("leaving")} className={cn("absolute inset-0 z-50 block", phase === "leaving" && "splash-out")}>
      <Scene id="splash" percent={100} under={name} className="art h-full" />
      <span className="sky-veil words absolute inset-x-0 top-0 block pb-10 pt-14 text-white">
        <Logo className="pop mx-auto block h-20 w-20" />
        <span ref={name} className="rise mt-4 block text-2xl font-medium">Prayer Partner</span>
      </span>
    </button>
  );
}
