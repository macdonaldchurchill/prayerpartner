import { useEffect, useState, type ReactNode } from "react";
import { createFileRoute } from "@tanstack/react-router";
import { Btn } from "@/components/ui";
import { haptic } from "@/lib/haptics";
import { APK, native, nativeStatus, onNative } from "@/lib/native";
import { PARTNER_URL } from "@/lib/partner";
import { usePrayer } from "@/lib/store";
import type { SessionSlot, Settings } from "@/lib/types";
import { cn } from "@/lib/cn";

const PRIVACY = "https://macdonaldchurchill.github.io/prayerpartner/privacy.html";

const TABS = [
  { id: "Reminders", label: "Times" },
  { id: "Prayer", label: "Prayer" },
  { id: "Bible", label: "Bible" },
  { id: "Appearance", label: "Look" },
  { id: "Haptics", label: "Touch" },
  { id: "Privacy", label: "Private" },
  { id: "General", label: "App" },
] as const;
type Tab = (typeof TABS)[number]["id"];

const MODES = [
  { id: "gentle", label: "Gentle" },
  { id: "persistent", label: "Persistent" },
  { id: "focus", label: "Focus" },
] as const;

export const Route = createFileRoute("/settings")({ component: SettingsScreen });

function SettingsScreen() {
  const [tab, setTab] = useState<Tab>("Reminders");
  const [slot, setSlot] = useState<SessionSlot>("morning");
  const settings = usePrayer((s) => s.settings);
  const patch = usePrayer((s) => s.patchSettings);
  const resetAll = usePrayer((s) => s.resetAll);
  const [confirm, setConfirm] = useState(false);
  const [permission, setPermission] = useState<NotificationPermission | "unknown">("unknown");

  useEffect(() => {
    if (typeof Notification !== "undefined") setPermission(Notification.permission);
  }, []);

  const set = (partial: Partial<Settings>) => {
    haptic("select");
    patch(partial);
  };

  const current = slotFields(settings, slot);

  return (
    <main className="split flex h-full flex-col px-5 pt-4">
      <h1 className="text-xl font-medium">Settings</h1>
      <TimeRing
        slot={slot}
        morningOn={settings.morningOn}
        afternoonOn={settings.afternoonOn}
        nightOn={settings.nightOn}
        time={current.time}
        label={current.label}
        onSelect={(next) => {
          haptic("select");
          setSlot(next);
          setTab("Reminders");
        }}
      />
      <div className="mt-2 grid grid-cols-7 gap-1" role="tablist">
        {TABS.map((item) => (
          <button
            key={item.id}
            type="button"
            role="tab"
            aria-selected={tab === item.id}
            onClick={() => {
              haptic("select");
              setTab(item.id);
            }}
            className={cn(
              "h-10 text-[0.6875rem] font-normal leading-none",
              tab === item.id ? "bg-ink text-on-ink" : "text-muted",
            )}
          >
            {item.label}
          </button>
        ))}
      </div>

      <section className="mt-3 wide:short:mt-2 flex min-h-0 flex-1 flex-col pb-3 wide:flex-none" role="tabpanel">
        {tab === "Reminders" && (
          <div className="flex flex-col gap-3 short:gap-2 wide:short:gap-1">
            <div className="grid grid-cols-3">
              {MODES.map((mode) => (
                <button
                  key={mode.id}
                  type="button"
                  onClick={() => set({ mode: mode.id })}
                  className={cn(
                    "h-10 text-xs font-normal",
                    settings.mode === mode.id ? "bg-primary text-on-primary" : "bg-cloud text-ink ring-1 ring-line",
                  )}
                >
                  {mode.label}
                </button>
              ))}
            </div>
            <div className="bg-cloud p-4 shadow-card ring-1 ring-line short:p-3">
              <div className="flex items-end justify-between gap-3">
                <p className="text-sm font-medium">{current.label}</p>
                <p className="text-sm font-medium tabular-nums">{current.time}</p>
              </div>
              <div className="relative mt-3 h-2 bg-line">
                <div className="absolute inset-y-0 left-0 bg-primary" style={{ width: `${dayShare(current.time)}%` }} />
              </div>
              <div className="mt-3 flex items-center gap-2">
                <input
                  type="time"
                  value={current.time}
                  onChange={(e) => set(current.patchTime(e.target.value))}
                  className="h-11 flex-1 bg-mist px-2 text-sm font-normal text-ink ring-1 ring-line outline-none"
                />
                <button
                  type="button"
                  onClick={() => set(current.patchOn(!current.on))}
                  className={cn("h-11 w-16 text-xs font-normal", current.on ? "bg-primary text-on-primary" : "bg-mist ring-1 ring-line")}
                >
                  {current.on ? "On" : "Off"}
                </button>
              </div>
              {settings.mode === "persistent" && (
                <div className="mt-3 grid grid-cols-3">
                  {([15, 30, 60] as const).map((mins) => (
                    <button
                      key={mins}
                      type="button"
                      onClick={() => set({ intervalMin: mins })}
                      className={cn(
                        "h-9 text-xs font-normal",
                        settings.intervalMin === mins ? "bg-ink text-on-ink" : "text-muted",
                      )}
                    >
                      {mins} min
                    </button>
                  ))}
                </div>
              )}
            </div>
            <div className="grid gap-2 tiny:grid-cols-2">
              {(["morning", "afternoon", "night"] as const)
                .filter((item) => item !== slot)
                .map((item) => {
                  const other = slotFields(settings, item);
                  return (
                    <button
                      key={item}
                      type="button"
                      onClick={() => {
                        haptic("select");
                        setSlot(item);
                      }}
                      className="flex h-12 items-center gap-3 bg-cloud px-3 text-left ring-1 short:h-11 tiny:justify-between ring-line"
                    >
                      <span className="w-24 text-sm font-medium tiny:w-auto">{other.label}</span>
                      <span className="relative h-1.5 min-w-0 flex-1 bg-line tiny:hidden">
                        <span className="absolute inset-y-0 left-0 bg-primary" style={{ width: `${dayShare(other.time)}%` }} />
                      </span>
                      <span className="w-12 text-right text-xs tabular-nums text-muted">{other.time}</span>
                    </button>
                  );
                })}
            </div>
            <div className="flex items-center justify-between gap-4">
              <Toggle label="Sound" on={settings.sound} onToggle={() => set({ sound: !settings.sound })} />
              <Toggle label="Vibrate" on={settings.vibrate} onToggle={() => set({ vibrate: !settings.vibrate })} />
            </div>
            {native ? <PhoneReminders /> : null}
            {!native && permission !== "granted" && permission !== "unknown" && (
              <Btn
                tone="ink"
                onClick={() => {
                  if (typeof Notification === "undefined") return;
                  void Notification.requestPermission().then((result) => {
                    setPermission(result);
                    haptic("select");
                  });
                }}
              >
                Allow reminders
              </Btn>
            )}
          </div>
        )}

        {tab === "Prayer" && (
          <Panel>
            <p className="text-sm font-medium">Meditation</p>
            <p className="mt-1 text-3xl font-medium">{settings.meditationMin} minutes</p>
            <div className="mt-3 grid grid-cols-3">
              {([3, 5, 10] as const).map((mins) => (
                <button
                  key={mins}
                  type="button"
                  onClick={() => set({ meditationMin: mins })}
                  className={cn("h-10 text-xs", settings.meditationMin === mins ? "bg-primary text-on-primary" : "text-muted")}
                >
                  {mins} min
                </button>
              ))}
            </div>
            <div className="mt-4 flex flex-col gap-1">
              <Toggle label={PARTNER_URL ? "Voice in ready prayers" : "Voice"} on={settings.narration} onToggle={() => set({ narration: !settings.narration })} />
            </div>
          </Panel>
        )}

        {tab === "Bible" && (
          <Panel>
            <p className="text-3xl font-medium">Bible version</p>
            <div className="mt-4 grid gap-2">
              <Choice on={settings.bible === "web"} onClick={() => set({ bible: "web" })}>
                World English Bible
              </Choice>
              <Choice on={settings.bible === "brenton"} onClick={() => set({ bible: "brenton" })}>
                Brenton Bible
              </Choice>
            </div>
          </Panel>
        )}

        {tab === "Appearance" && (
          <Panel>
            <p className="text-3xl font-medium">{settings.appearance === "sky" ? "Day" : "Dusk"}</p>
            <div className="mt-4 grid grid-cols-2">
              <Choice on={settings.appearance === "sky"} onClick={() => set({ appearance: "sky" })}>
                Day
              </Choice>
              <Choice on={settings.appearance === "dusk"} onClick={() => set({ appearance: "dusk" })}>
                Dusk
              </Choice>
            </div>
          </Panel>
        )}

        {tab === "Haptics" && (
          <Panel>
            <p className="text-3xl font-medium">{settings.haptics ? "On" : "Off"}</p>
            <div className="mt-4">
              <Toggle label="Haptic feedback" on={settings.haptics} onToggle={() => set({ haptics: !settings.haptics })} />
            </div>
          </Panel>
        )}

        {tab === "Privacy" && (
          <Panel>
            <p className="text-sm leading-relaxed">
              {PARTNER_URL
                ? "Your request goes to our prayer service and Google Gemini only to write your prayers. We do not store it. Your notes and history stay on this phone. There is no account."
                : "Your prayers stay on this phone. You can save a copy from the App tab. There is no account, and nothing is sent anywhere."}{native ? "" : " Reminders work while the app is open."}
            </p>
            <p className="mt-3 text-sm leading-relaxed">For people aged 18 and over. Prayers are written by AI, so read them with your Bible.</p>
            <a href={PRIVACY} target="_blank" rel="noreferrer" className="press mt-4 flex h-11 items-center justify-center bg-water-soft text-sm text-water">
              Privacy policy
            </a>
          </Panel>
        )}

        {tab === "General" && (
          <Panel>
            <p className="text-3xl font-medium">{nativeStatus()?.version ?? "2.0"}</p>
            <p className="mt-1 text-sm text-muted">Prayer Partner</p>
            <button
              type="button"
              className="mt-4 flex h-11 w-full items-center justify-center bg-ink text-sm text-on-ink"
              onClick={() => {
                const snap = usePrayer.getState();
                const copy = JSON.stringify({ request: snap.request, completions: snap.completions, settings: snap.settings }, null, 2);
                if (native) return native.saveText("prayer-partner.json", copy);
                const blob = new Blob([copy], { type: "application/json" });
                const link = document.createElement("a");
                link.href = URL.createObjectURL(blob);
                link.download = "prayer-partner.json";
                link.click();
                URL.revokeObjectURL(link.href);
              }}
            >
              Save a copy
            </button>
            <label className="mt-2 flex h-11 cursor-pointer items-center justify-center bg-cloud text-sm ring-1 ring-line">
              Bring a copy back
              <input
                type="file"
                accept="application/json"
                className="sr-only"
                onChange={(event) => {
                  const file = event.target.files?.[0];
                  if (!file) return;
                  void file.text().then((text) => {
                    try {
                      usePrayer.getState().importBackup(JSON.parse(text));
                    } catch {
                      /* ignore a file that is not a prayer copy */
                    }
                  });
                }}
              />
            </label>
            {!native && /android/i.test(navigator.userAgent) ? (
              <a href={APK} className="press mt-2 flex h-11 items-center justify-center bg-water-soft text-sm text-water">
                Get the Android app
              </a>
            ) : null}
            <div className="mt-4">
              {!confirm ? (
                <Btn tone="ghost" onClick={() => setConfirm(true)}>
                  Clear data
                </Btn>
              ) : (
                <div className="flex gap-2">
                  <Btn
                    tone="ink"
                    onClick={() => {
                      resetAll();
                      setConfirm(false);
                    }}
                  >
                    Clear all
                  </Btn>
                  <Btn tone="ghost" onClick={() => setConfirm(false)}>
                    Cancel
                  </Btn>
                </div>
              )}
            </div>
          </Panel>
        )}
      </section>
    </main>
  );
}

function TimeRing({
  slot,
  morningOn,
  afternoonOn,
  nightOn,
  time,
  label,
  onSelect,
}: {
  slot: SessionSlot;
  morningOn: boolean;
  afternoonOn: boolean;
  nightOn: boolean;
  time: string;
  label: string;
  onSelect: (slot: SessionSlot) => void;
}) {
  const r = 74;
  const c = 2 * Math.PI * r;
  const gap = 16;
  const dash = (c - gap * 3) / 3;
  const arcs: { id: SessionSlot; color: string; on: boolean }[] = [
    { id: "morning", color: "var(--color-primary)", on: morningOn },
    { id: "afternoon", color: "var(--color-water)", on: afternoonOn },
    { id: "night", color: "#8cb8ea", on: nightOn },
  ];

  return (
    <div className="art grid shrink-0 place-items-center short:hidden wide:grid wide:bg-water-soft">
    <div className="relative mt-1 h-52 w-52 mid:h-40 mid:w-40 wide:h-80 wide:w-80">
      <svg viewBox="0 0 200 200" className="h-full w-full" aria-hidden="true">
        {arcs.map((arc, index) => (
          <circle
            key={arc.id}
            cx="100"
            cy="100"
            r={r}
            fill="none"
            stroke={arc.on ? arc.color : "var(--color-line)"}
            strokeWidth={slot === arc.id ? 16 : 11}
            strokeDasharray={`${dash} ${c - dash}`}
            strokeDashoffset={-index * (dash + gap)}
            transform="rotate(-84 100 100)"
            className="transition-[stroke-width] duration-200"
          />
        ))}
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <p className="text-3xl font-medium tabular-nums tracking-tight">{time}</p>
        <p className="mt-1 text-xs text-muted">{label}</p>
      </div>
      {arcs.map((arc, index) => (
        <button
          key={arc.id}
          type="button"
          aria-label={arc.id}
          aria-pressed={slot === arc.id}
          onClick={() => onSelect(arc.id)}
          className="absolute inset-6"
          style={{ clipPath: wedge(index) }}
        />
      ))}
    </div>
    </div>
  );
}

function wedge(index: number) {
  const start = -90 + index * 120;
  return `polygon(50% 50%, ${point(start)}, ${point(start + 120)})`;
}

function point(deg: number) {
  const rad = ((deg - 90) * Math.PI) / 180;
  const x = 50 + Math.cos(rad) * 70;
  const y = 50 + Math.sin(rad) * 70;
  return `${x}% ${y}%`;
}

function Panel({ children }: { children: ReactNode }) {
  return <div className="bg-cloud p-4 shadow-card ring-1 ring-line">{children}</div>;
}

function Choice({ on, onClick, children }: { on: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn("h-11 text-sm font-normal", on ? "bg-primary text-on-primary" : "bg-mist text-ink ring-1 ring-line")}
    >
      {children}
    </button>
  );
}

function Toggle({ label, on, onToggle }: { label: string; on: boolean; onToggle: () => void }) {
  return (
    <button type="button" onClick={onToggle} className="flex h-11 items-center gap-3 text-left">
      <span className="text-sm font-medium">{label}</span>
      <span className={cn("inline-flex h-6 w-11 items-center px-0.5", on ? "bg-primary" : "bg-line")}>
        <span className={cn("size-5 bg-cloud transition-transform duration-200", on && "translate-x-5")} />
      </span>
      <span className="sr-only">{on ? "On" : "Off"}</span>
    </button>
  );
}

function dayShare(time: string) {
  const [h, m] = time.split(":").map(Number);
  return Math.max(4, Math.min(100, Math.round((((h || 0) * 60 + (m || 0)) / 1440) * 100)));
}

function slotFields(settings: Settings, slot: SessionSlot) {
  if (slot === "afternoon") {
    return {
      label: "Afternoon",
      time: settings.afternoonTime,
      on: settings.afternoonOn,
      patchTime: (afternoonTime: string) => ({ afternoonTime }),
      patchOn: (afternoonOn: boolean) => ({ afternoonOn }),
    };
  }
  if (slot === "night") {
    return {
      label: "Night",
      time: settings.nightTime,
      on: settings.nightOn,
      patchTime: (nightTime: string) => ({ nightTime }),
      patchOn: (nightOn: boolean) => ({ nightOn }),
    };
  }
  return {
    label: "Morning",
    time: settings.morningTime,
    on: settings.morningOn,
    patchTime: (morningTime: string) => ({ morningTime }),
    patchOn: (morningOn: boolean) => ({ morningOn }),
  };
}

/** In the Android app: make sure the phone may ring, and let the person hear it. */
function PhoneReminders() {
  const [status, setStatus] = useState(nativeStatus);
  const [waiting, setWaiting] = useState(false);
  useEffect(() => onNative("status", () => setStatus(nativeStatus())), []);
  useEffect(() => {
    if (!waiting) return;
    const id = window.setTimeout(() => setWaiting(false), 12000);
    return () => window.clearTimeout(id);
  }, [waiting]);
  if (!status) return null;
  if (!status.notify || !status.exact) {
    return (
      <Btn className="w-full" onClick={() => native?.askReminders()}>
        {status.notify ? "Ring on the exact minute" : "Allow reminders"}
      </Btn>
    );
  }
  return (
    <div className="grid grid-cols-2 gap-2">
      <Btn
        disabled={waiting}
        onClick={() => {
          haptic("tap");
          setWaiting(true);
          native?.testReminder(10);
        }}
      >
        {waiting ? "Close the app now" : "Test the ring"}
      </Btn>
      <Btn tone="ghost" onClick={() => native?.appSettings()}>
        Not ringing?
      </Btn>
    </div>
  );
}
