import { useEffect, useMemo, useState } from "react";
import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { Pause, Play } from "lucide-react";
import { Scene, SLOT_SCENE, type SceneId } from "@/components/scene";
import { SheepScene } from "@/components/sheep-scene";
import { Btn } from "@/components/ui";
import { localDate } from "@/lib/dates";
import { haptic } from "@/lib/haptics";
import { cn } from "@/lib/cn";
import { WORDS, wordsFit } from "@/lib/fit-text";
import { useWide } from "@/lib/layout";
import { native } from "@/lib/native";
import { guidedPrayer, pagesOf, praiseFor } from "@/lib/prayers";
import { passageFor } from "@/lib/scripture";
import { pauseSpeech, resumeSpeech, speak, stopSpeech } from "@/lib/speech";
import { usePartner } from "@/lib/partner";
import { rainSound } from "@/lib/sound";
import { usePrayer } from "@/lib/store";
import { readingLine } from "@/lib/voice";
import { SLOT_LABEL, type SessionSlot } from "@/lib/types";

export const Route = createFileRoute("/session")({
  validateSearch: (search: Record<string, unknown>): { slot: SessionSlot } => {
    const slot = search.slot;
    if (slot === "morning" || slot === "afternoon" || slot === "night") return { slot };
    return { slot: "morning" };
  },
  component: SessionRoute,
});

type Stage = "prayer" | "scripture" | "praise" | "still" | "done";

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
    return "prayer";
  });
  const [page, setPage] = useState(0);
  const [voice, setVoice] = useState<"idle" | "playing" | "paused">("idle");
  const [now, setNow] = useState(() => Date.now());
  const [note, setNote] = useState("");
  const [justFinished, setJustFinished] = useState(false);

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
  const [useReady, setUseReady] = useState(false);
  const mine = partner.state === "ready" && !useReady ? partner.prayer : null;
  const waiting = !mine && !useReady && partner.state !== "off";
  // `spoken` is empty for a person's own prayer: it was written for them, so there is no recording of it.
  const prayer = useMemo(() => {
    if (mine) return { title: mine.title, shown: mine.lines, spoken: [] as string[] };
    return request ? guidedPrayer({ text: request.text, category: request.category, slot, date: today }) : null;
  }, [mine, request, slot, today]);
  const wide = useWide();
  const care = (partner.state === "ready" || partner.state === "away") && partner.care;
  const pages = useMemo(() => pagesOf(prayer?.shown ?? [], wordsFit(care ? 120 : 0)), [prayer, wide, care]);
  useEffect(() => setPage((n) => Math.min(n, Math.max(0, pages.length - 1))), [pages]);
  const passage = mine
    ? mine.passage
    : request
    ? passageFor(request.category, slot, settings.bible, today)
    : null;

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

  const praise = mine ? { kicker: "Thank Him", text: mine.praise } : praiseFor(slot, today);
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

  const leave = () => {
    haptic("tap");
    stopSpeech();
    void navigate({ to: "/prayer" });
  };

  return (
    <main className="split flex h-full flex-col px-5 pt-4">
      <header className="flex items-center justify-between gap-3">
        <div>
          <p className="text-xs text-muted">{SLOT_LABEL[slot]}</p>
          <h1 className="text-xl font-medium">{stageTitle(stage)}</h1>
        </div>
        <button type="button" onClick={leave} className="h-11 whitespace-nowrap px-2 text-sm">
          {focus ? "Leave" : "Back"}
        </button>
      </header>
      <StageDots stage={stage} />
      <section className="mt-3 flex min-h-0 flex-1 flex-col">
        {stage === "prayer" && waiting && (
          <WritingStage away={partner.state === "away"} care={partner.state === "away" && partner.care} onAgain={askAgain} onReady={() => setUseReady(true)} />
        )}
        {stage === "prayer" && !waiting && (
          <PrayerStage
            scene={SLOT_SCENE[slot]}
            title={prayer?.title ?? ""}
            care={care}
            text={pages[page]?.text ?? ""}
            page={page}
            pages={pages.length}
            voice={voice}
            onVoice={recorded ? () => voiceButton(() => readPrayer(pages[page]?.first ?? 0)) : undefined}
            onPrev={() => turnTo(Math.max(0, page - 1))}
            onNext={() => {
              haptic("tap");
              if (page < pages.length - 1) turnTo(page + 1);
              else {
                stopSpeech();
                setVoice("idle");
                setStage("scripture");
              }
            }}
          />
        )}
        {stage === "scripture" && passage && (
          <CopyStage
            scene="scripture"
            kicker={passage.ref}
            body={passage.text}
            note={passage.reflection}
            action="Continue"
            playing={voice === "playing"}
            onPlay={recorded ? () => voiceButton(() => speakLines([readingLine(passage.ref, passage.text)])) : undefined}
            onAction={() => {
              stopSpeech();
              setVoice("idle");
              haptic("tap");
              setStage("praise");
            }}
          />
        )}
        {stage === "praise" && (
          <CopyStage
            scene="praise"
            kicker={praise.kicker}
            body={praise.text}
            action="Continue"
            playing={voice === "playing"}
            onPlay={recorded ? () => voiceButton(() => speakLines([readingLine(praise.kicker, praise.text)])) : undefined}
            onAction={() => {
              stopSpeech();
              setVoice("idle");
              haptic("tap");
              setStage("still");
            }}
          />
        )}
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
            onComplete={() => {
              const added = completeSession(slot);
              if (added) haptic("success");
              setJustFinished(added);
              setStage("done");
            }}
          />
        )}
        {stage === "done" && (
          <DoneStage
            note={note}
            onNote={setNote}
            onHome={() => {
              if (note.trim()) completeSession(slot, note);
              void navigate({ to: "/reward", search: { slot, ...(justFinished ? { fresh: true } : {}) } });
            }}
          />
        )}
      </section>
    </main>
  );
}

function stageTitle(stage: Stage) {
  if (stage === "prayer") return "Prayer";
  if (stage === "scripture") return "Scripture";
  if (stage === "praise") return "Praise";
  if (stage === "still") return "Meditation";
  return "Amen";
}

function StageDots({ stage }: { stage: Stage }) {
  const order: Stage[] = ["prayer", "scripture", "praise", "still", "done"];
  const index = order.indexOf(stage);
  return (
    <div className="mt-3 flex gap-1.5" aria-hidden="true">
      {order.map((item, i) => (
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

function WritingStage({ away, care, onAgain, onReady }: { away: boolean; care: boolean; onAgain: () => void; onReady: () => void }) {
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <p className="mt-2 text-base leading-relaxed" role="status">
        {away ? "I could not write your prayer just now." : "Your prayer is being written from your own words."}
      </p>
      {care ? <CareNote /> : null}
      <p className="mt-1 text-sm text-muted">{away ? "Check your internet and try again, or pray with a ready prayer for now." : "Take a slow breath. Bring it to mind."}</p>
      <Scene id="listen" className="art -mx-5 mt-3 min-h-28 flex-1" />
      {away ? (
        <div className="foot mb-3 mt-3 flex gap-2">
          <Btn tone="ghost" className="flex-1" onClick={onReady}>
            Ready prayer
          </Btn>
          <Btn className="flex-1" onClick={onAgain}>
            Try again
          </Btn>
        </div>
      ) : (
        <div className="mb-3 mt-3 h-1 overflow-hidden bg-line">
          <div className="writing h-full bg-primary" />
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
  pages,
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
  pages: number;
  voice: "idle" | "playing" | "paused";
  onVoice?: () => void;
  onPrev: () => void;
  onNext: () => void;
}) {
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="shrink-0 grow">
        <p className="mb-1.5 text-xs font-medium text-accent">{title}</p>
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
          {page < pages - 1 ? "Continue" : "Amen"}
        </Btn>
      </div>
    </div>
  );
}

function CopyStage({
  scene,
  kicker,
  body,
  note,
  action,
  playing,
  onPlay,
  onAction,
}: {
  scene: SceneId;
  kicker: string;
  body: string;
  note?: string;
  action: string;
  playing: boolean;
  onPlay?: () => void;
  onAction: () => void;
}) {
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="shrink-0 grow">
        <p className="text-xs font-medium text-accent">{kicker}</p>
        <p className={cn("mt-2 leading-relaxed", body.length < 230 ? "text-xl tiny:text-base" : body.length < 340 ? "text-lg tiny:text-base" : "text-base tiny:text-[0.9375rem]")}>{body}</p>
        {note ? <p className="mt-2 text-sm text-muted">{note}</p> : null}
      </div>
      <Scene id={scene} className="art picture -mx-5 mt-3" />
      <div className="foot mb-3 mt-3 flex items-center gap-2">
        {onPlay ? <PlayButton playing={playing} onClick={onPlay} /> : null}
        <Btn className="flex-1" onClick={onAction}>
          {action}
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

function DoneStage({
  note,
  onNote,
  onHome,
}: {
  note: string;
  onNote: (value: string) => void;
  onHome: () => void;
}) {
  // The steps are finished, so it rains. Nobody has to ask for it.
  useEffect(() => rainSound(7), []);
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <p className="text-sm font-normal leading-relaxed">Your prayer is kept. The cloud is full.</p>
      <Scene id="amen" className="art -mx-5 mt-3 min-h-28 flex-1" />
      <label className="mt-3 block text-center text-sm font-medium" htmlFor="note">
        A note
      </label>
      <input
        id="note"
        value={note}
        maxLength={120}
        onChange={(e) => onNote(e.target.value)}
        placeholder="If you wish"
        className="mt-2 h-12 w-full bg-cloud px-3 text-center text-sm font-normal ring-1 ring-line outline-none"
      />
      <div className="foot mb-3 mt-auto pt-3">
        <Btn className="w-full" onClick={onHome}>
          Done
        </Btn>
      </div>
    </div>
  );
}
