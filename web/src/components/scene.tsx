import { useEffect, useRef } from "react";
import { cn } from "@/lib/cn";
import { art, loadArt, SHEEP_ART, type ArtName } from "@/lib/art";
import { drawCloud, drawSheep, GROUND, soak, water } from "@/lib/sheep-art";
import { drift, fireflies, layer, petals, place, Rain, rays, runCanvas, stars, type Frame, type Place } from "@/lib/stage";
import type { SessionSlot } from "@/lib/types";

/** One shepherd, one flock, many moments. */
export type SceneId = "splash" | "morning" | "afternoon" | "night" | "scripture" | "praise" | "amen" | "journey" | "embrace";
export const SLOT_SCENE: Record<SessionSlot, SceneId> = { morning: "morning", afternoon: "afternoon", night: "night" };

const NEEDS: Record<SceneId, ArtName[]> = {
  splash: ["splash-sky", "splash-land", "shepherd", "held-wool"],
  scripture: ["splash-sky", "splash-land", "shepherd"],
  embrace: ["splash-sky", "splash-land", "shepherd"],
  morning: ["morning"],
  afternoon: ["meadow-sky", "meadow-land", "shepherd"],
  night: ["night-sky", "night-land", "shepherd-night"],
  praise: ["meadow-sky", "meadow-land", "shepherd", ...SHEEP_ART],
  amen: ["rain-sky", "rain-land", "shepherd", "bigcloud"],
  journey: ["meadow-sky", "meadow-land", ...SHEEP_ART],
};

const LABEL: Record<SceneId, string> = {
  splash: "A shepherd holds his sheep close in a sunny meadow",
  scripture: "The shepherd smiles, holding his sheep",
  embrace: "The shepherd hugs his sheep",
  morning: "The shepherd kneels in prayer at sunrise, a sheep beside him",
  afternoon: "The shepherd and his sheep in bright daylight",
  night: "The shepherd and his sheep under the stars",
  praise: "Sheep leap for joy around the shepherd",
  amen: "A full cloud begins to rain over the shepherd and his sheep",
  journey: "The flock walks across the hills",
};

// The shepherd in the 1080 x 1920 painting
const MAN = { x: 188, y: 631, w: 650, h: 825 };

function shepherd(f: Frame, p: Place, name: "shepherd" | "shepherd-night", level = 0) {
  const img = art(name);
  if (!img) return;
  const { ctx, t } = f;
  const breath = 1 + Math.sin(t * 1.5) * 0.0045;
  const x = p.x + MAN.x * p.s;
  const w = MAN.w * p.s;
  const h = MAN.h * p.s * breath;
  const y = p.y + (MAN.y + MAN.h) * p.s - h;
  ctx.drawImage(img, x, y, w, h);
  const wool = art("held-wool");
  if (level > 0.01 && wool) {
    const cw = 520;
    const ch = 660;
    // the held sheep runs from 32% to 86% of the cut-out
    const wet = water(wool, cw, ch, ch * (0.87 - 0.57 * level), t, 6);
    soak(ctx, wet, x, y, w, h);
  }
}

function hopper(f: Frame, p: Place, x: number, y: number, size: number, phase: number, o: { flip?: boolean; high?: number; night?: number; id?: string } = {}) {
  const c = (f.t * 1.25 + phase) % 1;
  const air = c > 0.25 && c < 0.8 ? Math.sin(((c - 0.25) / 0.55) * Math.PI) : 0;
  const { ctx } = f;
  ctx.save();
  ctx.translate(p.x + x * p.s, p.y + y * p.s);
  ctx.fillStyle = "rgba(30,60,10,0.22)";
  ctx.beginPath();
  ctx.ellipse(0, 0, size * p.s * 0.33 * (1 - air * 0.3), size * p.s * 0.035, 0, 0, Math.PI * 2);
  ctx.fill();
  const k = (size * p.s) / 350;
  ctx.scale(o.flip ? -k : k, k);
  ctx.translate(-200, -GROUND);
  drawSheep(ctx, {
    level: 0,
    t: f.t,
    lift: air * (o.high ?? 60),
    tuck: air,
    squash: c < 0.25 ? Math.sin((c / 0.25) * Math.PI) * 0.09 : -0.05 * air,
    sway: Math.sin(f.t * 2 + phase * 6) * 5,
    eyes: "happy",
    sheep: o.id,
    night: o.night,
  });
  ctx.restore();
}

function draw(id: SceneId, f: Frame, rain: Rain, level: number, wet: { v: number }) {
  const { ctx, w, h, t, dt, calm } = f;
  const slow = 1.03 + 0.03 * Math.sin(t * 0.16);
  if (id === "morning") {
    const img = art("morning");
    if (!img) return;
    const s = Math.max(w / 1080, h / 1440, Math.min(w / 820, h / 900)) * slow;
    const x = Math.min(0, Math.max(w - 1080 * s, w / 2 - 560 * s));
    const y = Math.min(0, Math.max(h - 1440 * s, h * 0.55 - 840 * s));
    ctx.drawImage(img, x, y, 1080 * s, 1440 * s);
    rays(ctx, x + 800 * s, y + 745 * s, 620 * s, t, 0.2);
    petals(ctx, w, h, t, 9, true);
    return;
  }
  if (id === "journey") {
    const p = place(w, h, 540, 1230, 900, 900, slow);
    layer(ctx, "meadow-sky", p, 1, drift(t, p), 1.07);
    rays(ctx, p.x + 540 * p.s, p.y + 1200 * p.s, 800 * p.s, t, 0.13);
    layer(ctx, "meadow-land", p);
    const span = 1500;
    const walk = (i: number, y: number, size: number, speed: number, gap: number) =>
      hopper(f, p, ((t * speed + i * gap) % span) - 210, y, size, i * 0.37, { high: 26 });
    for (let i = 0; i < 4; i++) walk(i, 1352, 120, 26, 375);
    for (let i = 0; i < 3; i++) walk(i, 1500, 330, 52, 500);
    petals(ctx, w, h, t, 7);
    return;
  }
  const night = id === "night";
  const close = id === "scripture" || id === "embrace";
  const full = id === "splash";
  const p = full
    ? place(w, h, 540, 960, 1080, 1920, 1.02)
    : id === "praise"
      ? place(w, h, 520, 1110, 1000, 1000, slow)
      : id === "amen"
        ? place(w, h, 520, 960, 860, 1160, slow)
        : place(w, h, close ? 540 : 520, close ? 960 : 1010, close ? 640 : 820, close ? 720 : 1000, slow);
  const set: [ArtName, ArtName] = night ? ["night-sky", "night-land"] : id === "amen" ? ["rain-sky", "rain-land"] : full || close ? ["splash-sky", "splash-land"] : ["meadow-sky", "meadow-land"];
  layer(ctx, set[0], p, 1, drift(t, p), 1.07);
  const sunX = p.x + (full || close ? 690 : 540) * p.s;
  if (night) {
    stars(ctx, w, p.y + 1250 * p.s, t);
    rays(ctx, p.x + 760 * p.s, p.y + 300 * p.s, 700 * p.s, t, 0.05, "170,200,255");
  } else if (id !== "amen") rays(ctx, sunX, p.y + 1000 * p.s, 900 * p.s, t, 0.13);
  if (id === "amen") {
    drawCloud(ctx, { x: p.x + 540 * p.s + Math.sin(t * 0.5) * 8, y: p.y + 520 * p.s, width: 900 * p.s, wet: 0.75 });
    if (!calm) rain.fall(16, dt, () => ({ x: p.x + (180 + Math.random() * 720) * p.s, y: p.y + 690 * p.s, floor: p.y + (1420 + Math.random() * 160) * p.s }), 0.8);
  }
  layer(ctx, set[1], p);
  if (id === "praise") {
    hopper(f, p, 170, 1300, 240, 0.1, { high: 90 });
    hopper(f, p, 905, 1310, 250, 0.55, { flip: true, high: 90 });
  }
  shepherd(f, p, night ? "shepherd-night" : "shepherd", full ? level : 0);
  if (id === "praise") {
    hopper(f, p, 250, 1530, 330, 0.35, { high: 80 });
    hopper(f, p, 840, 1540, 330, 0.8, { flip: true, high: 80 });
    petals(ctx, w, h, t, 26, true);
  } else if (night) fireflies(ctx, w, p.y + 1150 * p.s, h, t);
  else if (id === "amen") {
    rain.draw(ctx, dt, 0.8);
    rain.drawBits(ctx, dt, 0.8);
  } else petals(ctx, w, h, t, 9);
  if (full) {
    // When the held sheep is full the rain comes
    wet.v += ((level > 0.97 ? 1 : 0) - wet.v) * Math.min(1, dt * 1.6);
    if (wet.v > 0.02) {
      ctx.fillStyle = `rgba(20,52,110,${0.3 * wet.v})`;
      ctx.fillRect(0, 0, w, h);
      drawCloud(ctx, { x: w / 2 + (1 - wet.v) * -w, y: p.y + 500 * p.s, width: w * 0.95, wet: 0.7 });
      if (!calm) rain.fall(110 * wet.v, dt, () => ({ x: Math.random() * w, y: -20, floor: h * (0.72 + Math.random() * 0.26) }));
    }
    rain.draw(ctx, dt);
    rain.drawBits(ctx, dt);
  }
}

export function Scene({ id, percent = 0, className }: { id: SceneId; percent?: number; className?: string }) {
  const ref = useRef<HTMLCanvasElement>(null);
  const goal = useRef(percent);
  goal.current = percent;
  const again = useRef<() => void>(() => undefined);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const rain = new Rain();
    const wet = { v: 0 };
    let level = goal.current / 100;
    let stop = () => undefined as void;
    let gone = false;
    void loadArt(NEEDS[id])
      .then(() => {
        if (gone) return;
        const run = runCanvas(el, (f) => {
          level = f.calm ? goal.current / 100 : level + (goal.current / 100 - level) * Math.min(1, f.dt * 1.9);
          draw(id, f, rain, level, wet);
        });
        stop = run.stop;
        again.current = run.redraw;
      })
      .catch(() => undefined);
    return () => {
      gone = true;
      stop();
    };
  }, [id]);
  useEffect(() => {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) again.current();
  }, [percent]);
  return (
    <div className={cn("relative overflow-hidden bg-water-soft", className)}>
      <canvas ref={ref} className="absolute inset-0 block h-full w-full" role="img" aria-label={LABEL[id]} />
    </div>
  );
}
