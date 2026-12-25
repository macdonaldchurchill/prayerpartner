import { useEffect, useRef } from "react";
import { cn } from "@/lib/cn";
import { loadArt, SHEEP_ART } from "@/lib/art";
import { drawCloud, drawSheep, GROUND, type Eyes } from "@/lib/sheep-art";
import { inRem } from "@/lib/layout";
import { drift, fireflies, layer, petals, Rain, rays, runCanvas, stars, type Place } from "@/lib/stage";

/**
 * home:  the sheep stands with today's water in it. At 100 it rains and the sheep hops.
 * pour:  a cloud arrives and rains into the sheep, from `from` up to `percent`.
 * still: the sheep lies down and rests while the cloud above slowly grows. `cloud` is 0 to 1.
 * The scene fills its box. `top` and `bottom` are pixels covered by words or buttons.
 */
type Props = {
  percent: number;
  mode?: "home" | "pour" | "still";
  from?: number;
  cloud?: number;
  sheep?: string;
  night?: boolean;
  top?: number;
  bottom?: number;
  className?: string;
  label?: string;
  onLevel?: (percent: number) => void;
  onFull?: () => void;
  onTap?: () => void;
};

const HOP = 0.78;
const POUR_START = 0.9;
const POUR_LENGTH = 2.6;
const clamp = (n: number) => Math.max(0, Math.min(1, n));
const ease = (n: number) => 1 - Math.pow(1 - clamp(n), 3);

export function SheepScene(props: Props) {
  const { percent, mode = "home", from, cloud = 0, sheep = "lamb", className, label, onTap, night, top = 0, bottom = 0 } = props;
  const canvas = useRef<HTMLCanvasElement>(null);
  const live = useRef({ ...props, mode, cloud, sheep, top, bottom });
  live.current = { ...props, mode, cloud, sheep, top, bottom };
  const poke = useRef<() => void>(() => undefined);
  const redraw = useRef<() => void>(() => undefined);
  const start = useRef(from ?? percent);

  useEffect(() => {
    const el = canvas.current;
    if (!el) return;
    let gone = false;
    let stop = () => undefined as void;
    let level = start.current / 100;
    let speed = 0;
    let slosh = 3;
    let hopAt = -1;
    let nextHop = 0.2;
    let hops = 0;
    let wasFull = level >= 0.999;
    let sent = -1;
    let wet = wasFull ? 1 : 0;
    const rain = new Rain();

    poke.current = () => {
      slosh = 11;
      if (hopAt < 0 && live.current.mode !== "still") hopAt = 0;
    };

    void loadArt([...SHEEP_ART, "sheep-rest", "sheep-rest-water", "bigcloud", "raincloud", "meadow-sky", "meadow-land", "rain-sky", "rain-land", ...(night ? (["night-sky", "night-land"] as const) : [])])
      .then(() => {
        if (gone) return;
        const run = runCanvas(el, ({ ctx, w, h, t, dt, calm }) => {
          const now = live.current;
          const goal = now.percent / 100;
          const pouring = now.mode === "pour" && t > POUR_START && t < POUR_START + POUR_LENGTH;

          if (calm) level = goal;
          else if (now.mode === "pour") {
            const p = clamp((t - POUR_START - 0.35) / POUR_LENGTH);
            level = start.current / 100 + (goal - start.current / 100) * (p * p * (3 - 2 * p));
          } else {
            speed += ((goal - level) * 26 - speed * 8.5) * dt;
            level += speed * dt;
            if (Math.abs(speed) > 0.02) slosh = Math.max(slosh, 7);
          }
          const shown = Math.round(level * 100);
          if (shown !== sent) {
            sent = shown;
            now.onLevel?.(shown);
          }
          const full = level >= 0.995 && goal >= 0.995 && now.mode !== "still";
          if (full && !wasFull) {
            wasFull = true;
            hopAt = 0;
            slosh = 13;
            for (let i = 0; i < 30; i++) rain.splash(60 + Math.random() * 270, 170 + Math.random() * 110, 1, 340);
            now.onFull?.();
          }
          if (!full) wasFull = false;
          slosh += ((pouring ? 6 : 3) - slosh) * Math.min(1, dt * 1.8);
          wet = calm ? (full ? 1 : 0) : clamp(wet + (full || pouring ? dt * 1.4 : -dt * 0.6));

          // Hop: crouch, spring up, land, settle
          let lift = 0;
          let squash = 0;
          let tuck = 0;
          if (full && hopAt < 0 && !calm) {
            nextHop -= dt;
            if (nextHop <= 0) hopAt = 0;
          }
          if (hopAt >= 0) {
            const before = hopAt / HOP;
            hopAt += dt;
            const p = hopAt / HOP;
            if (p < 0.2) squash = Math.sin((p / 0.2) * Math.PI * 0.5) * 0.13;
            else if (p < 0.72) {
              const a = Math.sin(((p - 0.2) / 0.52) * Math.PI);
              lift = a * (full ? 58 : 26);
              tuck = a;
              squash = -0.07 * a;
            } else squash = Math.sin(((p - 0.72) / 0.28) * Math.PI) * 0.12;
            if (before < 0.72 && p >= 0.72) {
              slosh = Math.max(slosh, full ? 10 : 8);
              if (full) {
                rain.splash(110, GROUND, 7, 190);
                rain.splash(270, GROUND, 7, 190);
              }
            }
            if (p >= 1) {
              hopAt = -1;
              hops += 1;
              nextHop = hops % 3 === 0 ? 1.7 : 0.05; // three quick hops, then a rest
            }
          }

          // Where things stand
          const footY = h - now.bottom - Math.max(14, (h - now.bottom) * 0.045);
          const still = now.mode === "still";
          const s = Math.min((w / 400) * (still ? 0.7 : 0.97), (footY - inRem(now.top)) / (still ? 560 : 425));
          const ps = Math.max(w / 1080, footY / 1440, (h - footY) / 480);
          const p: Place = { s: ps, x: (w - 1080 * ps) / 2, y: footY - 1440 * ps };

          // Land and sky
          if (night) {
            layer(ctx, "night-sky", p, 1, drift(t, p), 1.07);
            stars(ctx, w, p.y + 1200 * ps, t);
            layer(ctx, "night-land", p);
          } else {
            const grey = still ? 0 : ease(wet);
            layer(ctx, "meadow-sky", p, 1, drift(t, p), 1.07);
            layer(ctx, "rain-sky", p, grey, drift(t, p), 1.07);
            if (grey < 1) rays(ctx, p.x + 540 * ps, p.y + 1210 * ps, 900 * ps, t, 0.13 * (1 - grey));
            layer(ctx, "meadow-land", p);
            layer(ctx, "rain-land", p, grey * 0.8);
          }

          ctx.save();
          ctx.translate(w / 2, footY);
          ctx.scale(s, s);
          ctx.translate(-200, -GROUND);
          const left = 200 - w / 2 / s;
          const right = 200 + w / 2 / s;
          const sky = GROUND - footY / s;
          const cloudY = still ? Math.max(sky + inRem(now.top) / s + 90, -40) : Math.max(sky + inRem(now.top) / s + 24, 40);
          const cloudW = Math.min(330, (right - left) * 0.8);

          // Shadow
          const near = 1 - lift / 140;
          ctx.fillStyle = night ? "rgba(0,8,30,0.4)" : "rgba(35,60,8,0.3)";
          ctx.beginPath();
          ctx.ellipse(196, GROUND - 4, 138 * near, 13 * near, 0, 0, Math.PI * 2);
          ctx.fill();

          // Rain, then the cloud in front of where it starts
          if (!calm)
            rain.fall(full ? 105 : pouring ? 85 : 0, dt, () => {
              const into = pouring && !full;
              const x = into ? 80 + Math.random() * 190 : left + Math.random() * (right - left);
              return { x, y: into ? cloudY + 20 : sky - 20, floor: into ? 170 + Math.abs(x - 170) * 0.25 : GROUND - 16 + Math.random() * 46, into };
            });
          rain.draw(ctx, dt, 1, (d) => {
            if (d.into) slosh = Math.min(8, slosh + 0.2);
          });
          // While someone is still, the cloud gathers: it starts small and grows
          if (still) drawCloud(ctx, { x: 200 + Math.sin(t * 0.35) * 7, y: cloudY, width: cloudW * (0.5 + 0.62 * Math.sqrt(now.cloud)) * (1 + 0.012 * Math.sin(t * 0.9)), night });
          else if (now.mode === "pour" || wet > 0.01) {
            const arrive = calm ? 1 : ease(now.mode === "pour" ? t / 0.9 : wet);
            drawCloud(ctx, { x: 190 + (1 - arrive) * -420 + Math.sin(t * 0.5) * 7, y: cloudY, width: cloudW, night });
          }

          let eyes: Eyes = "open";
          if (still) eyes = "sleep";
          else if (full || hopAt >= 0 || pouring) eyes = "happy";
          else if (t % 4.2 > 4.05) eyes = "blink";
          drawSheep(ctx, {
            level,
            t,
            slosh: calm ? 2 : slosh,
            squash: squash + Math.sin(t * (still ? 1.1 : 1.9)) * (still ? 0.011 : 0.007),
            lift,
            tuck,
            sway: still ? Math.sin(t * 0.55) * 3 : Math.sin(t * 0.9) * 4 + (full ? Math.sin(t * 5) * 6 : 0),
            eyes,
            rest: still,
            sheep: now.sheep,
            night: night ? 1 : 0,
          });
          rain.drawBits(ctx, dt);
          ctx.restore();
          if (night) fireflies(ctx, w, footY - 160, h, t);
          else if (!full && !pouring) petals(ctx, w, h, t, 7);
        });
        stop = run.stop;
        redraw.current = run.redraw;
      })
      .catch(() => undefined);
    return () => {
      gone = true;
      stop();
    };
  }, [night]);

  useEffect(() => {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) redraw.current();
  }, [percent, cloud, sheep, mode]);

  const box = cn("absolute inset-0 block h-full w-full overflow-hidden bg-water-soft", className);
  const picture = <canvas ref={canvas} className="block h-full w-full" role="img" aria-label={label ?? `Your sheep is ${percent} percent full`} />;
  if (!onTap) return <div className={box}>{picture}</div>;
  return (
    <button
      type="button"
      className={cn(box, "outline-offset-[-3px]")}
      onClick={() => {
        poke.current();
        onTap();
      }}
    >
      {picture}
    </button>
  );
}

/** One still picture of a sheep, for the flock, the week and the calendar. */
export function SheepStill({ sheep = "lamb", percent = 0, locked = false, className }: { sheep?: string; percent?: number; locked?: boolean; className?: string }) {
  const ref = useRef<HTMLCanvasElement>(null);
  useEffect(() => {
    const el = ref.current;
    const ctx = el?.getContext("2d");
    if (!el || !ctx) return;
    let watch: ResizeObserver | undefined;
    let gone = false;
    const draw = () => {
      const box = el.getBoundingClientRect();
      const dpr = Math.min(3, window.devicePixelRatio || 1);
      el.width = Math.max(1, Math.round(box.width * dpr));
      el.height = Math.max(1, Math.round(box.height * dpr));
      const s = Math.min(el.width / 356, el.height / 392);
      ctx.setTransform(s, 0, 0, s, el.width / 2 - 200 * s, el.height - 446 * s);
      const line = getComputedStyle(el).getPropertyValue("--color-line").trim() || "#d5e1f0";
      drawSheep(ctx, { level: percent / 100, t: 1, slosh: 5, sheep, eyes: percent >= 100 ? "happy" : "open", shadowOnly: locked ? line : undefined });
    };
    void loadArt([...SHEEP_ART, "bigcloud", "raincloud"])
      .then(() => {
        if (gone) return;
        draw();
        watch = new ResizeObserver(draw);
        watch.observe(el);
      })
      .catch(() => undefined);
    return () => {
      gone = true;
      watch?.disconnect();
    };
  }, [sheep, percent, locked]);
  return <canvas ref={ref} aria-hidden="true" className={cn("block h-full w-full", className)} />;
}
