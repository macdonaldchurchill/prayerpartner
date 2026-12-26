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
    <main className="split flex h-full flex-col px-5 pt-4">
      <h1 className="text-balance text-center text-lg font-medium">What are you praying for?</h1>
      <div className="mt-4 flex min-h-20 tiny:mt-2 bg-cloud p-3 shadow-card ring-1 ring-line">
        <textarea
          value={text}
          maxLength={400}
          onChange={(e) => setText(e.target.value)}
          placeholder="Lord, please..."
          className="h-24 min-h-14 max-h-full tiny:h-14 w-full resize-none bg-transparent text-sm font-normal leading-relaxed text-ink outline-none"
        />
      </div>
      <div className="mt-3 tiny:mt-2 grid shrink-0 grid-cols-2 gap-2 tiny:gap-1.5">
        {CATEGORIES.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => {
              haptic("select");
              setCategory(item.id);
            }}
            className={cn(
              "press flex h-12 tiny:h-10 items-center px-3 text-left text-balance text-xs leading-tight",
              category === item.id ? "bg-primary text-on-primary" : "bg-cloud text-ink ring-1 ring-line",
            )}
          >
            {item.label}
          </button>
        ))}
      </div>
      <Scene id="listen" className="art -mx-5 mt-3 min-h-0 flex-1 [@media(min-height:620px)]:min-h-28" />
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
