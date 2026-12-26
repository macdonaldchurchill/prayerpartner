import { useEffect } from "react";
import { useNavigate, useRouterState } from "@tanstack/react-router";
import { BottomNav } from "@/components/nav";
import { Splash } from "@/components/splash";
import { Btn } from "@/components/ui";
import { dueSlot } from "@/lib/reminders";
import { prepare } from "@/lib/partner";
import { localDate } from "@/lib/dates";
import { native, syncReminders } from "@/lib/native";
import { haptic } from "@/lib/haptics";
import { usePrayer } from "@/lib/store";
import { SLOT_LABEL } from "@/lib/types";

export function Frame({ children }: { children: React.ReactNode }) {
  const navigate = useNavigate();
  const path = useRouterState({ select: (s) => s.location.pathname });
  const tone = usePrayer((s) => s.settings.appearance);
  const hideNav = path.startsWith("/session") || path.startsWith("/welcome") || path.startsWith("/reward");
  const ready = usePrayer((s) => s.ready);
  const onboarded = usePrayer((s) => s.settings.onboarded);
  const hydrate = usePrayer((s) => s.hydrate);

  useEffect(() => {
    void hydrate();
  }, [hydrate]);

  useEffect(() => {
    if (!ready || onboarded || path.startsWith("/welcome")) return;
    void navigate({ to: "/welcome" });
  }, [ready, onboarded, path, navigate]);

  useReminders(ready);

  useEffect(() => {
    if (!ready || !native) return;
    syncReminders(usePrayer.getState());
    return usePrayer.subscribe(syncReminders);
  }, [ready]);
  const request = usePrayer((s) => s.request);
  const prayedToday = usePrayer((s) => s.completions.some((c) => c.date === localDate()));
  useEffect(() => {
    if (ready) prepare(request, prayedToday);
  }, [ready, request, prayedToday]);
  useEffect(() => native?.dusk(tone === "dusk"), [tone]);

  return (
    <div data-tone={tone} className="h-dvh overflow-hidden bg-sky text-ink">
      <div className="relative flex h-full w-full flex-col bg-mist pl-[env(safe-area-inset-left)] pr-[env(safe-area-inset-right)] wide:flex-row-reverse">
        <div className="flex min-h-0 min-w-0 flex-1 flex-col">
          <div key={path} className="screen-in min-h-0 flex-1 overflow-hidden">{ready ? children : null}</div>
          <ReminderBanner />
        </div>
        {!hideNav && <BottomNav />}
        {onboarded && <Splash />}
      </div>
    </div>
  );
}

function useReminders(ready: boolean) {
  const navigate = useNavigate();
  useEffect(() => {
    if (!ready) return;
    const tick = () => {
      const state = usePrayer.getState();
      state.ensureToday();
      const fresh = usePrayer.getState();
      if (!fresh.settings.onboarded) return;
      const slot = dueSlot(fresh);
      if (!slot) return;
      if (fresh.banner?.slot === slot) return;
      fresh.noteFired(slot);
      const visible = document.visibilityState === "visible";
      if (fresh.settings.mode === "focus" && visible) {
        void navigate({ to: "/session", search: { slot } });
      } else {
        fresh.setBanner({ slot });
      }
      if (!native && typeof Notification !== "undefined" && Notification.permission === "granted") {
        const options: NotificationOptions & { vibrate?: number[] } = {
          body: `Time for ${SLOT_LABEL[slot].toLowerCase()} prayer. Your Shepherd is waiting for you.`,
          tag: `prayer-${slot}`,
          silent: !fresh.settings.sound,
        };
        if (fresh.settings.vibrate) options.vibrate = [60, 40, 60];
        try {
          const note = new Notification("Prayer Partner", options);
          note.onclick = () => {
            window.focus();
            note.close();
            void navigate({ to: "/session", search: { slot } });
          };
        } catch {
          /* notifications can fail without a user gesture */
        }
      }
    };
    tick();
    const id = window.setInterval(tick, 15000);
    return () => window.clearInterval(id);
  }, [ready, navigate]);
}

function ReminderBanner() {
  const banner = usePrayer((s) => s.banner);
  const path = useRouterState({ select: (s) => s.location.pathname });
  const navigate = useNavigate();
  const snooze = usePrayer((s) => s.snooze);
  const dismissToday = usePrayer((s) => s.dismissToday);
  if (!banner || path.startsWith("/session") || path.startsWith("/welcome") || path.startsWith("/reward") || path.startsWith("/settings") || path.startsWith("/request")) return null;
  const slot = banner.slot;
  return (
    <div className="mx-3 mb-2 flex items-center gap-2 bg-ink px-2 py-1 text-on-ink shadow-card">
      <p className="min-w-0 flex-1 truncate text-xs font-normal">{SLOT_LABEL[slot]}</p>
      <Btn
        tone="primary"
        className="h-10 px-3"
        onClick={() => {
          haptic("tap");
          usePrayer.getState().setBanner(null);
          void navigate({ to: "/session", search: { slot } });
        }}
      >
        Begin
      </Btn>
      <Btn tone="soft" className="h-10 bg-cloud px-3 text-ink" onClick={() => snooze(slot)}>
        Snooze
      </Btn>
      <button type="button" className="h-8 whitespace-nowrap px-1 text-xs font-normal" onClick={() => dismissToday(slot)}>
        Dismiss
      </button>
    </div>
  );
}
