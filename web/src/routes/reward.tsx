import { useEffect, useRef, useState } from "react";
import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { SheepScene } from "@/components/sheep-scene";
import { Btn } from "@/components/ui";
import { enabledSlots, goalPercent, isKept, localDate } from "@/lib/dates";
import { flockStats, ownedIds, sheepById } from "@/lib/flock";
import { haptic } from "@/lib/haptics";
import { shareSheep } from "@/lib/share";
import { rainSound } from "@/lib/sound";
import { usePrayer } from "@/lib/store";
import { SLOT_LABEL, type SessionSlot } from "@/lib/types";

type Search = { slot: SessionSlot; fresh?: boolean };

export const Route = createFileRoute("/reward")({
  validateSearch: (search: Record<string, unknown>): Search => ({
    slot: search.slot === "afternoon" || search.slot === "night" ? search.slot : "morning",
    ...(search.fresh === true ? { fresh: true } : {}),
  }),
  component: Reward,
});

function Reward() {
  const navigate = useNavigate();
  const { slot, fresh } = Route.useSearch();
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const patchSettings = usePrayer((s) => s.patchSettings);
  const slots = enabledSlots(settings);
  const today = localDate();
  const percent = goalPercent(completions, today, slots);
  const kept = slots.filter((s) => isKept(completions, today, s)).length;

  // Compare with and without this prayer, so a sheep is announced once and only once.
  const without = completions.filter((c) => !(c.date === today && c.slot === slot));
  const had = ownedIds(flockStats(without, slots));
  const won = fresh ? ownedIds(flockStats(completions, slots)).filter((id) => !had.includes(id)) : [];
  const from = fresh ? goalPercent(without, today, slots) : percent;

  const [shown, setShown] = useState(from);
  const [settled, setSettled] = useState(!fresh);
  const [gift, setGift] = useState(false);
  const stop = useRef<() => void>(() => undefined);
  const full = percent >= 100;
  const night = settings.appearance === "dusk";

  useEffect(() => {
    stop.current = rainSound(full ? 8 : 4.5);
    // When the day is full, the words wait for the water (onFull), not for a clock.
    const id = full ? 0 : window.setTimeout(() => setSettled(true), 3700);
    return () => {
      window.clearTimeout(id);
      stop.current();
    };
  }, []);

  const home = () => {
    haptic("tap");
    void navigate({ to: "/" });
  };

  if (gift && won.length) {
    const sheep = sheepById(won[won.length - 1]);
    return (
      <main className="split flex h-full flex-col px-5 pb-5">
        <div className="art relative -mx-5 mb-4 min-h-0 flex-1">
          <SheepScene percent={percent} sheep={sheep.id} night={night} top={110} onTap={() => haptic("select")} label={sheep.name} />
          <div className="sky-veil pointer-events-none absolute inset-x-0 top-0 h-40 pt-8 text-center text-white">
            <p className="rise text-sm">A new sheep joins your flock</p>
            <h1 className="pop mt-1 text-4xl font-medium" style={{ animationDelay: "120ms" }}>
              {sheep.name}
            </h1>
          </div>
        </div>
        <Btn
          className="h-14 w-full text-base"
          onClick={() => {
            patchSettings({ activeSheep: sheep.id });
            home();
          }}
        >
          Pray with {sheep.name}
        </Btn>
        <Btn tone="ghost" className="mt-2 w-full" onClick={home}>
          Keep {sheepById(settings.activeSheep).name}
        </Btn>
      </main>
    );
  }

  return (
    <main className="split flex h-full flex-col px-5 pb-5">
      <div className="art relative -mx-5 min-h-0 flex-1">
        <SheepScene
          percent={percent}
          from={from}
          mode={fresh ? "pour" : "home"}
          sheep={settings.activeSheep}
          night={night}
          top={118}
          onLevel={setShown}
          onFull={() => {
            haptic("rain");
            setSettled(true);
          }}
          onTap={() => haptic("select")}
        />
        <div className="sky-veil pointer-events-none absolute inset-x-0 top-0 h-44 pt-7 text-center text-white">
          <p className="text-6xl font-medium leading-none tabular-nums">{shown}%</p>
          <p className="mt-2 text-sm">{full && settled ? "Full. Today is kept." : `${SLOT_LABEL[slot]} prayer · ${kept} of ${slots.length} today`}</p>
        </div>
      </div>
      <div className="flex min-h-20 flex-col justify-center py-2 text-center">
        {settled ? (
          full ? (
            <p className="rise text-sm leading-relaxed">
              “If the clouds be full of rain, they empty themselves upon the earth.”
              <span className="mt-1 block text-xs text-muted">Ecclesiastes 11:3</span>
            </p>
          ) : (
            <p className="rise pt-2 text-sm text-muted">
              {slots.length - kept === 1 ? "One more prayer and it rains." : `${slots.length - kept} more prayers and it rains.`}
            </p>
          )
        ) : null}
      </div>
      <div className="flex gap-2">
        {full ? (
          <Btn
            tone="ghost"
            className="h-14 flex-1"
            onClick={() => {
              haptic("tap");
              void shareSheep({ sheep: settings.activeSheep, percent, title: "My sheep is full today" });
            }}
          >
            Share
          </Btn>
        ) : null}
        <Btn
          className="h-14 flex-[2] text-base"
          onClick={() => {
            haptic("tap");
            stop.current();
            if (won.length) setGift(true);
            else home();
          }}
        >
          {won.length ? "See what came" : "Home"}
        </Btn>
      </div>
    </main>
  );
}
