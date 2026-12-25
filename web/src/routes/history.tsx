import { useState } from "react";
import { createFileRoute } from "@tanstack/react-router";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { SheepStill } from "@/components/sheep-scene";
import { StreakBadge } from "@/components/streak";
import { enabledSlots, goalPercent, isKept, localDate, shiftDate } from "@/lib/dates";
import { haptic } from "@/lib/haptics";
import { usePrayer } from "@/lib/store";
import { SLOT_LABEL, SLOTS } from "@/lib/types";
import { cn } from "@/lib/cn";

export const Route = createFileRoute("/history")({ component: History });

function monthCells(anchor: string) {
  const [y, m] = anchor.split("-").map(Number);
  const first = new Date(y, m - 1, 1);
  const start = new Date(first);
  start.setDate(1 - first.getDay());
  const cells: string[] = [];
  for (let i = 0; i < 42; i++) cells.push(localDate(new Date(start.getFullYear(), start.getMonth(), start.getDate() + i)));
  return { year: y, month: m, cells };
}

function History() {
  const completions = usePrayer((s) => s.completions);
  const settings = usePrayer((s) => s.settings);
  const today = localDate();
  const slots = enabledSlots(settings);
  const [selected, setSelected] = useState(today);
  const [cursor, setCursor] = useState(today);
  const { year, month, cells } = monthCells(cursor);
  const title = new Date(year, month - 1, 1).toLocaleDateString(undefined, { month: "long", year: "numeric" });
  const percent = goalPercent(completions, selected, slots);
  const keptToday = SLOTS.filter((slot) => isKept(completions, selected, slot));

  return (
    <main className="flex h-full flex-col px-5 pt-4 wide:flex-row wide:items-center wide:gap-10 wide:overflow-y-auto wide:px-8 wide:py-4">
      <div className="flex min-h-0 flex-1 flex-col wide:h-full wide:justify-center">
      <div className="flex items-center justify-between">
        <StreakBadge percent={goalPercent(completions, today, slots)} large />
        <div className="flex gap-2">
          <button type="button" aria-label="Month before" className="press grid h-11 w-11 place-items-center bg-cloud ring-1 ring-line" onClick={() => setCursor(shiftDate(`${year}-${String(month).padStart(2, "0")}-01`, -1))}><ChevronLeft className="size-5" /></button>
          <button type="button" aria-label="Month after" className="press grid h-11 w-11 place-items-center bg-cloud ring-1 ring-line" onClick={() => setCursor(shiftDate(`${year}-${String(month).padStart(2, "0")}-28`, 10))}><ChevronRight className="size-5" /></button>
        </div>
      </div>
      <h1 className="mt-2 text-center text-base font-medium">{title}</h1>
      <div className="mt-2 tiny:mt-1 grid grid-cols-7 gap-1 text-center text-[0.6875rem] text-muted">
        {["S", "M", "T", "W", "T", "F", "S"].map((day, index) => (
          <span key={`${day}${index}`}>{day}</span>
        ))}
      </div>
      <div className="mt-1 grid max-h-[27rem] min-h-0 flex-1 auto-rows-fr grid-cols-7 gap-1">
        {cells.map((date) => {
          const inMonth = Number(date.slice(5, 7)) === month;
          const share = goalPercent(completions, date, slots);
          const active = date === selected;
          return (
            <button
              key={date}
              type="button"
              onClick={() => {
                haptic("select");
                setSelected(date);
              }}
              className={cn(
                "relative min-h-9 short:min-h-8 tiny:min-h-6 overflow-hidden text-xs",
                inMonth ? "bg-cloud" : "text-muted opacity-50",
                active && "ring-2 ring-ink",
              )}
            >
              {share > 0 ? <span className="absolute inset-x-0 bottom-0 bg-[#7cc8f0]" style={{ height: `${share}%` }} aria-hidden="true" /> : null}
              <span className={cn("relative", share >= 60 && "text-[#171717]")}>{Number(date.slice(-2))}</span>
            </button>
          );
        })}
      </div>
      </div>
      <div className="pb-3 wide:flex-1">
      <div className="mt-3 tiny:mt-1 flex items-center gap-3 bg-cloud p-2 ring-1 ring-line wide:flex-col wide:py-6 wide:text-center">
        <div className="h-20 w-20 short:h-14 short:w-14 shrink-0 wide:h-60 wide:w-60">
          <SheepStill percent={percent} sheep={settings.activeSheep} />
        </div>
        <div>
          <p className="text-2xl font-medium leading-none text-water">{percent}%</p>
          <p className="mt-1 text-sm text-muted">{selected === today ? "full today" : "full that day"}</p>
        </div>
      </div>
      {keptToday.length === 0 ? (
        <p className="mt-3 text-sm text-muted">No prayer this day</p>
      ) : (
        <ul className="mt-2 grid grid-cols-3 gap-2">
          {keptToday.map((slot) => {
            const row = completions.find((item) => item.date === selected && item.slot === slot);
            const time = row ? new Date(row.completedAt).toLocaleTimeString(undefined, { hour: "numeric", minute: "2-digit" }) : "";
            return (
              <li key={slot} className="bg-water-soft px-2 py-2 text-center">
                <span className="block text-sm">{SLOT_LABEL[slot]}</span>
                <span className="block text-xs text-muted">{time}</span>
              </li>
            );
          })}
        </ul>
      )}
      </div>
    </main>
  );
}
