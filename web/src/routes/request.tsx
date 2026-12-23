import { useState } from "react";
import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { Scene } from "@/components/scene";
import { Btn } from "@/components/ui";
import { haptic } from "@/lib/haptics";
import { usePrayer } from "@/lib/store";
import { CATEGORIES, type CategoryId, type SessionSlot } from "@/lib/types";
import { cn } from "@/lib/cn";

type Search = { next?: SessionSlot };

export const Route = createFileRoute("/request")({
  validateSearch: (search: Record<string, unknown>): Search => {
    const next = search.next;
    if (next === "morning" || next === "afternoon" || next === "night") return { next };
    return {};
  },
  component: RequestScreen,
});

function RequestScreen() {
  const existing = usePrayer((s) => s.request);
  const saveRequest = usePrayer((s) => s.saveRequest);
  const navigate = useNavigate();
  const { next } = Route.useSearch();
  const [text, setText] = useState(existing?.text ?? "");
  const [category, setCategory] = useState<CategoryId | null>(existing?.category ?? null);
  const ready = text.trim().length > 0 && category !== null;

  return (
    <main className="flex h-full flex-col px-5 pt-4">
      <h1 className="text-2xl font-medium">What are you praying for?</h1>
      <p className="mt-1 text-sm text-muted">One request. Bring it every time you pray.</p>
      <div className="mt-4 bg-cloud p-3 shadow-card ring-1 ring-line">
        <textarea
          value={text}
          maxLength={400}
          onChange={(e) => setText(e.target.value)}
          placeholder="Lord, please..."
          className="h-24 w-full resize-none bg-transparent text-base font-normal leading-relaxed text-ink outline-none"
        />
      </div>
      <div className="mt-3 grid shrink-0 grid-cols-2 gap-2">
        {CATEGORIES.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => {
              haptic("select");
              setCategory(item.id);
            }}
            className={cn(
              "press flex h-12 items-center px-3 text-left text-[13px] leading-tight",
              category === item.id ? "bg-primary text-on-primary" : "bg-cloud text-ink ring-1 ring-line",
            )}
          >
            {item.label}
          </button>
        ))}
      </div>
      <Scene id="embrace" className="-mx-5 mt-3 min-h-0 flex-1" />
      <div className="mb-3 mt-3">
        <Btn
          className="w-full"
          disabled={!ready}
          onClick={() => {
            if (!category) return;
            haptic("success");
            saveRequest(text, category);
            if (next) void navigate({ to: "/session", search: { slot: next } });
            else void navigate({ to: "/" });
          }}
        >
          {next ? "Begin praying" : "Save"}
        </Btn>
      </div>
    </main>
  );
}
