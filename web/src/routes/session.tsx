import { useEffect, useMemo, useState } from "react";
import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { Pause, Play } from "lucide-react";
import { Scene, SLOT_SCENE, type SceneId } from "@/components/scene";
import { SheepScene } from "@/components/sheep-scene";
import { Btn } from "@/components/ui";
import { localDate } from "@/lib/dates";
import { haptic } from "@/lib/haptics";
import { cn } from "@/lib/cn";
import { pagesFor, WORDS } from "@/lib/fit-text";
import { useWide } from "@/lib/layout";
import { native } from "@/lib/native";
import { hymnFor, psalmFor, speakFor, STAGES, STAGE_TITLE, thanksFor, wordFor, type Reading, type Stage } from "@/lib/liturgy";
import { guidedPrayer, spareTitles } from "@/lib/prayers";
import { pauseSpeech, resumeSpeech, speak, stopSpeech } from "@/lib/speech";
import { spareTitle, usePartner } from "@/lib/partner";
import { rainSound } from "@/lib/sound";
import { usePrayer } from "@/lib/store";
import { SLOT_LABEL, type SessionSlot } from "@/lib/types";

export const Route = createFileRoute("/session")({
  validateSearch: (search: Record<string, unknown>): { slot: SessionSlot } => {
    const slot = search.slot;
    if (slot === "morning" || slot === "afternoon" || slot === "night") return { slot };
    return { slot: "morning" };
  },
  component: SessionRoute,
});

/** A reminder can open the next prayer while another is still on the screen. Each one starts from its beginning. */
function SessionRoute() {
  const { slot } = Route.useSearch();
  return <SessionScreen key={slot} slot={slot} />;
}

function SessionScreen({ slot }: { slot: SessionSlot }) {
  const navigate = useNavigate();
  const request = usePrayer((s) => s.request);
  const settings = usePrayer((s) => s.settings);
  const still = usePrayer((s) => s.still);
  const setStill = usePrayer((s) => s.setStill);
  const setActiveSlot = usePrayer((s) => s.setActiveSlot);
  const completeSession = usePrayer((s) => s.completeSession);
  const today = localDate();
  const focus = settings.mode === "focus";

  const [stage, setStage] = useState<Stage>(() => {
    if (
      still &&
      still.slot === slot &&
      still.date === today &&
      (still.running || still.remainingMs < settings.meditationMin * 60 * 1000)
    ) {
      return "still";
    }
    return "opening";
  });
  const [page, setPage] = useState(0);
  const [voice, setVoice] = useState<"idle" | "playing" | "paused">("idle");
  const [now, setNow] = useState(() => Date.now());

  useEffect(() => {
    setActiveSlot(slot);
    let lock: WakeLockSentinel | null = null;
    native?.keepAwake(true);
    if (!native && focus && navigator.wakeLock) {
      void navigator.wakeLock.request("screen").then((s) => {
        lock = s;
      }).catch(() => undefined);
    }
    return () => {
      setActiveSlot(null);
      stopSpeech();
      native?.keepAwake(false);
      void lock?.release();
    };
  }, [slot, focus, setActiveSlot]);

  useEffect(() => {
    if (!request) {
      void navigate({ to: "/request", search: { next: slot } });
    }
  }, [request, slot, navigate]);

  useEffect(() => {
    if (stage !== "still") return;
    const id = window.setInterval(() => setNow(Date.now()), 250);
    return () => window.clearInterval(id);
  }, [stage]);

  const [partner, askAgain] = usePartner(request, slot, today);
  // With no internet: the title of a prayer kept in the app, or null to go on without one
  const [spare, setSpare] = useState<string | null | undefined>(undefined);
  const mine = partner.state === "ready" && spare === undefined ? partner.prayer : null;
  const [opened, setOpened] = useState(partner.state === "off");
  const waiting = !opened && spare === undefined;
  // `spoken` is empty for a person's own prayer: it was written for them, so there is no recording of it.
  const prayer = useMemo(() => {
    if (mine) return { title: mine.title, shown: mine.lines, spoken: [] as string[] };
    return request ? guidedPrayer({ text: request.text, category: request.category, slot, date: today, title: spare }) : null;
  }, [mine, request, slot, today, spare]);
  const wide = useWide();
  const care = (partner.state === "ready" || partner.state === "away") && partner.care;
  const pages = useMemo(() => pagesFor(prayer?.shown ?? [], care ? 120 : 0), [prayer, wide, care]);
  useEffect(() => setPage((n) => Math.min(n, Math.max(0, pages.length - 1))), [pages]);
  const word: Reading & { teaching?: string[] } = mine?.passage ?? wordFor(request?.category ?? "other", slot, today);
  const worship = hymnFor(slot, today) ?? mine?.worship ?? psalmFor(slot, today);
  const thanks = mine?.thanks ?? thanksFor(slot, today);

  useEffect(() => {
    stopSpeech();
    setVoice("idle");
  }, [stage]);

  const duration = settings.meditationMin * 60 * 1000;
  const activeStill = still && still.slot === slot && still.date === today ? still : null;
  const remaining = activeStill
    ? activeStill.running && activeStill.endsAt
      ? Math.max(0, activeStill.endsAt - now)
      : activeStill.remainingMs
    : duration;
  const stillnessDone = Boolean(activeStill) && remaining <= 0;

  const recorded = settings.narration && !mine;
  const speakLines = (lines: string[], from = 0, onLine?: (index: number) => void) =>
    speak(lines, { onLine, onPause: () => setVoice("paused"), onEnd: () => setVoice("idle") }, from);
  // The pages turn by themselves as the voice reads
  const readPrayer = (from: number) =>
    speakLines(prayer?.spoken ?? [], from, (line) => setPage(pages.reduce((at, p, i) => (p.first <= line ? i : at), 0)));
  const turnTo = (next: number) => {
    setPage(next);
    if (voice === "playing") readPrayer(pages[next].first);
    else if (voice === "paused") {
      stopSpeech();
      setVoice("idle");
    }
  };
  const voiceButton = (start: () => void) => {
    if (voice === "playing") {
      pauseSpeech();
      setVoice("paused");
      return;
    }
    if (voice === "paused") {
      resumeSpeech();
      setVoice("playing");
      return;
    }
    haptic("tap");
    start();
    setVoice("playing");
  };

  const [fresh, setFresh] = useState(false);
  const go = (next: Stage) => {
    haptic("tap");
    stopSpeech();
    setVoice("idle");
    setStage(next);
  };

  const leave = () => {
    haptic("tap");
    stopSpeech();
    void navigate({ to: "/prayer" });
  };

  return (
    <main className="split flex h-full flex-col px-5 pt-4">
      <header className="relative text-center">
        <p className="text-xs text-muted">{SLOT_LABEL[slot]}</p>
        <h1 className="text-xl font-medium">{STAGE_TITLE[stage]}</h1>
        {stage === "amen" ? null : (
          <button type="button" onClick={leave} className="absolute -left-2 top-0 h-11 whitespace-nowrap px-2 text-sm">
            {focus ? "Leave" : "Back"}
          </button>
        )}
      </header>
      <StageDots stage={stage} />
      <section className="mt-3 flex min-h-0 flex-1 flex-col">
        {stage === "opening" && waiting && (
          <PrepareStage
            ready={partner.state === "ready"}
            away={partner.state === "away"}
            care={partner.state === "away" && partner.care}
            onOpen={() => setOpened(true)}
            onAgain={askAgain}
            onGoOn={() => {
              void spareTitle(spareTitles(request?.category ?? "other")).then((title) => {
                setSpare(title);
                if (!title) setStage("word");
              });
            }}
          />
        )}
        {stage === "opening" && !waiting && (
          <PrayerStage
            scene={SLOT_SCENE[slot]}
            title={prayer?.title ?? ""}
            care={care}
            text={pages[page]?.text ?? ""}
            page={page}
            voice={voice}
            onVoice={recorded ? () => voiceButton(() => readPrayer(pages[page]?.first ?? 0)) : undefined}
            onPrev={() => turnTo(Math.max(0, page - 1))}
            onNext={() => {
              if (page < pages.length - 1) {
                haptic("tap");
                turnTo(page + 1);
              } else go("word");
            }}
          />
        )}
        {stage === "word" && (
          <ReadStage key="word" scene="scripture" title={word.ref} lead={word.text} more={word.teaching ?? (word.intro ? [word.intro] : [])} onDone={() => go("worship")} />
        )}
        {stage === "worship" && <ReadStage key="worship" scene="praise" title={worship.ref} lead={worship.text} onDone={() => go("still")} />}
        {stage === "personal" && (
          <ReadStage key="personal" scene="listen" quote={request?.text} lead={speakFor(slot, today)} more={mine?.speak} centred onDone={() => go("thanks")} />
        )}
        {stage === "thanks" && (
          <ReadStage
            key="thanks"
            scene="journey"
            title={thanks.ref}
            lead={thanks.text}
            more={mine ? [mine.praise] : []}
            centred
            action="Amen"
            onDone={() => {
              const added = completeSession(slot);
              if (added) haptic("success");
              setFresh(added);
              setStage("amen");
            }}
          />
        )}
        {stage === "amen" && <AmenStage onEnd={() => void navigate({ to: "/reward", replace: true, search: { slot, ...(fresh ? { fresh: true } : {}) } })} />}
        {stage === "still" && (
          <StillStage
            sheep={settings.activeSheep}
            night={slot === "night" || settings.appearance === "dusk"}
            total={duration}
            remaining={remaining}
            running={Boolean(activeStill?.running)}
            started={Boolean(activeStill)}
            finished={stillnessDone}
            onStart={() => {
              haptic("tap");
              setStill({
                slot,
                date: today,
                remainingMs: duration,
                running: true,
                endsAt: Date.now() + duration,
              });
              setNow(Date.now());
            }}
            onPause={() => {
              if (!activeStill?.endsAt) return;
              haptic("tap");
              setStill({
                ...activeStill,
                running: false,
                endsAt: null,
                remainingMs: Math.max(0, activeStill.endsAt - Date.now()),
              });
            }}
            onResume={() => {
              if (!activeStill) return;
              haptic("tap");
              setStill({
                ...activeStill,
                running: true,
                endsAt: Date.now() + activeStill.remainingMs,
              });
              setNow(Date.now());
            }}
            onComplete={() => go("personal")}
          />
        )}
      </section>
    </main>
  );
}

function StageDots({ stage }: { stage: Stage }) {
  const index = stage === "amen" ? STAGES.length : STAGES.indexOf(stage);
  return (
    <div className="mt-3 flex gap-1.5" aria-hidden="true">
      {STAGES.map((item, i) => (
        <span key={item} className={i <= index ? "h-1 flex-1 bg-primary" : "h-1 flex-1 bg-line"} />
      ))}
    </div>
  );
}

function CareNote() {
  return (
    <p className="mb-3 mt-1 bg-water-soft p-3 text-sm leading-relaxed">
      You matter. If you are in danger, or thinking of ending your life, please call your emergency number (112 in Nigeria) or go to someone you trust now.
    </p>
  );
}

/** A quiet moment before the prayer, with a bar that fills. It never talks about how the prayer comes to be. */
function PrepareStage({ ready, away, care, onOpen, onAgain, onGoOn }: { ready: boolean; away: boolean; care: boolean; onOpen: () => void; onAgain: () => void; onGoOn: () => void }) {
  const [filled, setFilled] = useState(4);
  const [since] = useState(() => Date.now());
  useEffect(() => {
    if (away) return setFilled(4);
    if (ready) {
      // A prayer already on the phone opens straight away
      if (Date.now() - since < 400) return onOpen();
      setFilled(100);
      const id = window.setTimeout(onOpen, 550);
      return () => window.clearTimeout(id);
    }
    // Quick at first, slower as it goes, and never quite full until the prayer is there
    const id = window.setInterval(() => setFilled((n) => n + (96 - n) * 0.022), 400);
    return () => window.clearInterval(id);
  }, [ready, away]);
  return (
    <div className="flex min-h-0 flex-1 flex-col text-center">
      <p className="mt-2 text-balance text-xl leading-relaxed">{away ? (navigator.onLine ? "Today's prayer is not here yet." : "There is no internet right now.") : "Be still, and know that I am God."}</p>
      <p className="mt-1 text-sm text-muted">{away ? "God still hears you." : "Psalm 46:10"}</p>
      {care ? <CareNote /> : null}
      <Scene id="listen" className="art -mx-5 mt-3 min-h-28 flex-1" />
      {away ? (
        <div className="foot mb-3 mt-3 flex gap-2">
          <Btn tone="ghost" className="flex-1" onClick={onAgain}>
            Try again
          </Btn>
          <Btn className="flex-1" onClick={onGoOn}>
            Pray now
          </Btn>
        </div>
      ) : (
        <div role="progressbar" aria-label="Getting ready to pray" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(filled)} className="foot mb-6 mt-5 h-2.5 overflow-hidden bg-line">
          <div className="h-full bg-primary transition-[width] duration-500 ease-out motion-reduce:transition-none" style={{ width: `${filled}%` }} />
        </div>
      )}
    </div>
  );
}

function PrayerStage({
  scene,
  care,
  title,
  text,
  page,
  voice,
  onVoice,
  onPrev,
  onNext,
}: {
  scene: SceneId;
  care: boolean;
  title: string;
  text: string;
  page: number;
  voice: "idle" | "playing" | "paused";
  onVoice?: () => void;
  onPrev: () => void;
  onNext: () => void;
}) {
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="read shrink-0">
        <p className="mb-2 text-balance text-center text-sm font-medium text-accent">{title}</p>
        {care ? <CareNote /> : null}
        <div data-words className={cn("space-y-3", WORDS)}>
          {text.split("\n\n").map((words, i) => (
            <p key={i}>{words}</p>
          ))}
        </div>
      </div>
      <Scene id={scene} className="art picture -mx-5 mt-3" />
      <div className="foot mb-3 mt-3 flex items-center gap-2">
        {onVoice ? <PlayButton playing={voice === "playing"} onClick={onVoice} /> : null}
        {page > 0 && (
          <Btn tone="ghost" className="flex-1" onClick={onPrev}>
            Previous
          </Btn>
        )}
        <Btn className="flex-1" onClick={onNext}>
          Continue
        </Btn>
      </div>
    </div>
  );
}

/**
 * A reading, a psalm, a hymn or an invitation, and what is said about it. Long ones turn over like the prayer does.
 * The reading itself is centred. A teaching reads from the left, unless `centred`.
 */
function ReadStage({ scene, title, quote, lead, more = [], centred = false, action = "Continue", onDone }: { scene: SceneId; title?: string; quote?: string; lead: string; more?: string[]; centred?: boolean; action?: string; onDone: () => void }) {
  const wide = useWide();
  const [at, setAt] = useState(0);
  const pages = useMemo(() => {
    const parts = [...lead.split("\n\n"), ...more];
    return pagesFor(parts, quote ? 60 + 24 * Math.ceil(quote.length / 40) : 0);
  }, [lead, more.join(), quote, wide]);
  const leads = lead.split("\n\n").length;
  const page = Math.min(at, pages.length - 1);
  const last = page === pages.length - 1;
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="read shrink-0">
        {title ? <p className="mb-2 text-center text-sm font-medium text-accent">{title}</p> : null}
        {quote && page === 0 ? <p className="mb-3 bg-water-soft p-3 text-center text-sm leading-relaxed text-water">“{quote}”</p> : null}
        <div data-words className={cn("space-y-3", WORDS)}>
          {pages[page].text.split("\n\n").map((words, i) => (
            <p key={i} className={centred || pages[page].first + i < leads ? "text-center" : undefined}>
              {words}
            </p>
          ))}
        </div>
      </div>
      <Scene id={scene} className="art picture -mx-5 mt-3" />
      <div className="foot mb-3 mt-3 flex items-center gap-2">
        {page > 0 ? (
          <Btn
            tone="ghost"
            className="flex-1"
            onClick={() => {
              haptic("tap");
              setAt(page - 1);
            }}
          >
            Previous
          </Btn>
        ) : null}
        <Btn
          className="flex-1"
          onClick={() => {
            if (last) return onDone();
            haptic("tap");
            setAt(page + 1);
          }}
        >
          {last ? action : "Continue"}
        </Btn>
      </div>
    </div>
  );
}

function PlayButton({ playing, onClick }: { playing: boolean; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={playing ? "Pause" : "Play"}
      className="press grid h-12 w-12 shrink-0 place-items-center bg-ink text-on-ink"
    >
      {playing ? <Pause className="size-5" /> : <Play className="size-5" />}
    </button>
  );
}

function StillStage({
  sheep,
  night,
  total: whole,
  remaining,
  running,
  started,
  finished,
  onStart,
  onPause,
  onResume,
  onComplete,
}: {
  sheep: string;
  night: boolean;
  total: number;
  remaining: number;
  running: boolean;
  started: boolean;
  finished: boolean;
  onStart: () => void;
  onPause: () => void;
  onResume: () => void;
  onComplete: () => void;
}) {
  const total = Math.ceil(remaining / 1000);
  const m = Math.floor(total / 60);
  const s = total % 60;
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="art relative -mx-5 min-h-0 flex-1">
        <SheepScene mode="still" percent={0} cloud={started ? 1 - remaining / whole : 0} sheep={sheep} night={night} label="Your sheep rests while the cloud fills" />
      </div>
      {finished ? null : (
        <p className="mt-3 text-center text-5xl font-medium leading-none tabular-nums text-water wide:mt-auto wide:text-7xl">
          {`${m}:${String(s).padStart(2, "0")}`}
        </p>
      )}
      <div className="foot mb-3 mt-3 flex gap-2">
        {!finished && !started && (
          <Btn className="flex-1" onClick={onStart}>
            Start
          </Btn>
        )}
        {!finished && started && running && (
          <Btn tone="ghost" className="flex-1" onClick={onPause}>
            Pause
          </Btn>
        )}
        {!finished && started && !running && (
          <Btn className="flex-1" onClick={onResume}>
            Resume
          </Btn>
        )}
        <Btn className="flex-1" disabled={!finished} onClick={onComplete}>
          Continue
        </Btn>
      </div>
    </div>
  );
}

/** The steps are finished: the sheep in his arms fills, the rain falls, and the day's page follows by itself. */
function AmenStage({ onEnd }: { onEnd: () => void }) {
  const [level, setLevel] = useState(0);
  useEffect(() => {
    const quiet = rainSound(7);
    const fill = window.setTimeout(() => setLevel(100), 350);
    const next = window.setTimeout(onEnd, 7000);
    return () => {
      quiet();
      window.clearTimeout(fill);
      window.clearTimeout(next);
    };
  }, []);
  return (
    <button type="button" aria-label="Go on" onClick={onEnd} className="art relative -mx-5 min-h-0 flex-1">
      <Scene id="amen" percent={level} className="!absolute inset-0" />
    </button>
  );
}
