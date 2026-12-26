import { useEffect, useRef, type RefObject } from "react";
import { cn } from "@/lib/cn";
import { art, loadArt, SHEEP_ART, type ArtName } from "@/lib/art";
import { CLOUD_TALL, drawCloud, drawSheep, GROUND, soak, water } from "@/lib/sheep-art";
import { drift, fireflies, layer, petals, place, Rain, rays, runCanvas, stars, type Frame, type Place } from "@/lib/stage";
import type { SessionSlot } from "@/lib/types";

/** One shepherd, one flock, many moments. */
export type SceneId = "splash" | "morning" | "afternoon" | "night" | "scripture" | "praise" | "amen" | "journey" | "listen";
export const SLOT_SCENE: Record<SessionSlot, SceneId> = { morning: "morning", afternoon: "afternoon", night: "night" };

/** Paintings with their moving parts cut out. Boxes are x, y, width, height in the 1080 x 1920 picture. */
type Move = "breathe" | "sway" | "walk" | "trot";
type Painting = {
  /** what to keep in view: centre x, centre y, width, height */
  view: [number, number, number, number];
  /** where the sky meets the land; everything above it drifts */
  horizon: number;
  sun: [x: number, y: number, strength: number];
  parts: { art: ArtName; box: [number, number, number, number]; move: Move }[];
  /** the top of his hair, when something else, such as his staff, is higher */
  hair?: number;
};
const PAINTED: Partial<Record<SceneId, Painting>> = {
  scripture: { view: [550, 1050, 1000, 1080], horizon: 850, sun: [560, 800, 0.12], parts: [{ art: "scripture-fig", box: [49, 550, 1003, 1028], move: "breathe" }] },
  listen: { view: [550, 960, 1080, 860], horizon: 860, sun: [820, 720, 0.05], parts: [{ art: "listen-fig", box: [41, 560, 1030, 907], move: "breathe" }] },
  afternoon: { view: [560, 960, 1000, 1080], horizon: 800, sun: [860, 640, 0.05], parts: [{ art: "afternoon-fig", box: [145, 459, 726, 931], move: "breathe" }], hair: 590 },
  night: { view: [560, 930, 1000, 1240], horizon: 860, sun: [838, 282, 0.07], parts: [{ art: "night-fig", box: [343, 644, 349, 812], move: "breathe" }] },
  praise: { view: [510, 1010, 1080, 1180], horizon: 1240, sun: [490, 720, 0.16], parts: [{ art: "praise-fig", box: [136, 540, 738, 1013], move: "sway" }] },
  journey: {
    view: [560, 930, 1000, 1080], horizon: 880, sun: [885, 850, 0.17],
    parts: [
      { art: "journey-sheep", box: [86, 1176, 284, 394], move: "trot" },
      { art: "journey-fig", box: [231, 386, 607, 1360], move: "walk" },
    ],
  },
};

const NEEDS: Record<SceneId, ArtName[]> = {
  splash: ["splash-sky", "splash-land", "shepherd", "held-wool", "bigcloud"],
  morning: ["morning"],
  amen: ["rain-sky", "rain-land", "shepherd", "held-wool", "bigcloud"],
  afternoon: ["afternoon", "afternoon-fig"],
  night: ["night", "night-fig"],
  scripture: ["scripture", "scripture-fig"],
  listen: ["listen", "listen-fig"],
  journey: ["journey", "journey-fig", "journey-sheep"],
  praise: ["praise", "praise-fig", ...SHEEP_ART],
};

const LABEL: Record<SceneId, string> = {
  splash: "A shepherd holds his sheep close in a sunny meadow",
  scripture: "The shepherd reads from a big book while his sheep listen",
  listen: "The shepherd cups his ear to hear what his sheep whispers",
  morning: "The shepherd kneels in prayer at sunrise, a sheep beside him",
  afternoon: "The shepherd prays under a tree with a sheep asleep on his lap",
  night: "The shepherd prays by lantern light under the stars",
  praise: "The shepherd lifts his arms and sings while his sheep leap for joy",
  amen: "A full cloud begins to rain over the shepherd and his sheep",
  journey: "The shepherd walks the path with a lamb on his shoulders and the flock behind him",
};

/** Draws a cut-out in rows from its feet up, so it can lean and breathe like something alive. */
function part(f: Frame, p: Place, q: Painting["parts"][number]) {
  const img = art(q.art);
  if (!img) return;
  const { ctx, t } = f;
  const [bx, by, bw, bh] = q.box;
  let up = 0;
  let lean = 0;
  let tall = 1;
  if (q.move === "breathe") tall = 1 + Math.sin(t * 1.5) * 0.006;
  if (q.move === "sway") {
    lean = Math.sin(t * 1.7) * 26;
    up = Math.abs(Math.sin(t * 1.7)) * 12;
    tall = 1 + Math.sin(t * 3.4) * 0.012;
  }
  if (q.move === "walk") {
    up = Math.abs(Math.sin(t * 2.6)) * 11;
    lean = Math.sin(t * 2.6) * 9;
  }
  if (q.move === "trot") {
    up = Math.abs(Math.sin(t * 3.4 + 1)) * 15;
    lean = Math.sin(t * 3.4) * 5;
  }
  const rows = lean ? 40 : 1;
  const h = (bh * tall * p.s) / rows;
  const foot = p.y + (by + bh - up) * p.s;
  for (let i = 0; i < rows; i++) {
    const v = 1 - (i + 0.5) / rows;
    ctx.drawImage(img, 0, (i / rows) * img.height, img.width, img.height / rows, p.x + (bx + lean * v * v) * p.s, foot - (rows - i) * h, bw * p.s, h + 0.6);
  }
}

/** The painting itself, with its sky sliding: rows near the horizon hold still, rows above it move more. */
function backdrop(f: Frame, name: ArtName, p: Place, horizon: number) {
  const img = art(name);
  if (!img) return;
  const { ctx, t } = f;
  const k = img.width / 1080;
  const w = 1080 * p.s;
  const move = Math.sin(t * 0.14) * 24;
  const rows = 48;
  const step = horizon / rows;
  for (let i = 0; i < rows; i++) {
    const y = p.y + i * step * p.s;
    if (y > f.h || y + step * p.s < 0) continue;
    const far = 1 - (i + 0.5) / rows;
    const ease = far * far * (3 - 2 * far);
    const spare = 26 * ease; // stretch a little so the sides never show
    ctx.drawImage(img, 0, i * step * k, img.width, step * k, p.x + (move * ease - spare) * p.s, y, w + spare * 2 * p.s, step * p.s + 0.7);
  }
  ctx.drawImage(img, 0, horizon * k, img.width, img.height - horizon * k, p.x, p.y + horizon * p.s, w, (1920 - horizon) * p.s);
}

function glow(ctx: CanvasRenderingContext2D, x: number, y: number, r: number, color: string, alpha: number) {
  const g = ctx.createRadialGradient(x, y, 0, x, y, r);
  g.addColorStop(0, `rgba(${color},${alpha})`);
  g.addColorStop(1, `rgba(${color},0)`);
  ctx.save();
  ctx.globalCompositeOperation = "lighter";
  ctx.fillStyle = g;
  ctx.fillRect(x - r, y - r, r * 2, r * 2);
  ctx.restore();
}

function painted(id: SceneId, q: Painting, f: Frame) {
  const { ctx, w, h, t } = f;
  const [cx, cy, vw, vh] = q.view;
  const zoom = 1.02 + 0.02 * Math.sin(t * 0.16);
  // When the box is wide and low only a strip of the painting shows. Let it be the strip with his face.
  const strip = h / place(w, h, cx, cy, vw, vh, zoom).s;
  const head = (q.hair ?? Math.min(...q.parts.map((x) => x.box[1]))) - 30;
  const p = place(w, h, cx, Math.min(cy, head + strip / 2), vw, vh, zoom);
  const at = (x: number, y: number): [number, number] => [p.x + x * p.s, p.y + y * p.s];
  backdrop(f, q.parts[0].art.replace(/-.*/, "") as ArtName, p, q.horizon);
  const [sx, sy] = at(q.sun[0], q.sun[1]);
  rays(ctx, sx, sy, 950 * p.s, t, q.sun[2], id === "night" ? "170,200,255" : undefined);
  if (id === "night") stars(ctx, w, p.y + 760 * p.s, t);
  if (id === "praise") {
    hopper(f, p, 120, 1480, 250, 0.1, { high: 250 });
    hopper(f, p, 925, 1490, 250, 0.6, { flip: true, high: 250 });
  }
  q.parts.forEach((x) => part(f, p, x));
  if (id === "praise") {
    hopper(f, p, 215, 1690, 330, 0.35, { high: 130 });
    hopper(f, p, 850, 1700, 330, 0.85, { flip: true, high: 130 });
    petals(ctx, w, h, t, 26, true);
  } else if (id === "night") {
    const flame = 0.2 + 0.05 * Math.sin(t * 9) + 0.04 * Math.sin(t * 13.7);
    const [lx, ly] = at(758, 1375);
    glow(ctx, lx, ly, 430 * p.s, "255,176,72", flame);
    fireflies(ctx, w, p.y + 1050 * p.s, h, t);
  } else petals(ctx, w, h, t, id === "afternoon" ? 12 : 8);
}

// The shepherd in the 1080 x 1920 painting
const MAN = { x: 188, y: 631, w: 650, h: 825 };

function shepherd(f: Frame, p: Place, level = 0) {
  const img = art("shepherd");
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
    const top = 0.87 - 0.57 * level;
    soak(ctx, water(wool, cw, ch, ch * top, t, 6), x, y, w, h);
    // the held wool is painted very pale, so its curls are brought back over the water
    ctx.save();
    ctx.beginPath();
    ctx.rect(x, y + h * top, w, h);
    ctx.clip();
    ctx.globalCompositeOperation = "hard-light";
    ctx.globalAlpha *= 0.5;
    ctx.drawImage(curls(img, wool, cw, ch), x, y, w, h);
    ctx.restore();
  }
}

let curlsOf: HTMLCanvasElement | undefined;
/** The brush strokes of the held wool alone, in strong greys. Made once. */
function curls(img: CanvasImageSource, wool: CanvasImageSource, w: number, h: number) {
  if (curlsOf) return curlsOf;
  const c = document.createElement("canvas");
  c.width = w;
  c.height = h;
  const x = c.getContext("2d", { willReadFrequently: true })!;
  x.drawImage(img, 0, 0, w, h);
  x.globalCompositeOperation = "destination-in";
  x.drawImage(wool, 0, 0, w, h);
  const px = x.getImageData(0, 0, w, h);
  const d = px.data;
  let sum = 0;
  let n = 0;
  for (let i = 0; i < d.length; i += 4) if (d[i + 3] > 200) { sum += d[i] + d[i + 1] + d[i + 2]; n += 3; }
  const mean = sum / Math.max(1, n);
  for (let i = 0; i < d.length; i += 4) d[i] = d[i + 1] = d[i + 2] = 135 + ((d[i] + d[i + 1] + d[i + 2]) / 3 - mean) * 2.6;
  x.putImageData(px, 0, 0);
  return (curlsOf = c);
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

function draw(id: SceneId, f: Frame, rain: Rain, level: number, wet: { v: number }, clear: number) {
  const { ctx, w, h, t, dt, calm } = f;
  const slow = 1.03 + 0.03 * Math.sin(t * 0.16);
  if (id === "morning") {
    const img = art("morning");
    if (!img) return;
    const s = Math.max(w / 1080, h / 1440, Math.min(w / 820, h / 900)) * slow;
    const x = Math.min(0, Math.max(w - 1080 * s, w / 2 - 560 * s));
    // His hair starts at 435 in the painting and always stays in the frame
    const y = Math.min(0, Math.max(h - 1440 * s, h * 0.55 - 840 * s, -400 * s));
    ctx.drawImage(img, x, y, 1080 * s, 1440 * s);
    rays(ctx, x + 800 * s, y + 745 * s, 620 * s, t, 0.2);
    petals(ctx, w, h, t, 9, true);
    return;
  }
  const q = PAINTED[id];
  if (q) return painted(id, q, f);

  // Splash and Amen are built from the first shepherd picture
  const full = id === "splash";
  const p = full ? place(w, h, 540, 960, 1080, 1920, 1.02) : place(w, h, 520, 960, 860, 1160, slow);
  const cloudW = Math.min(w * 0.84, 900 * p.s);
  const cloudH = cloudW * CLOUD_TALL;
  let cloudY = p.y + 520 * p.s;
  if (full) {
    // From the top: the words, the cloud, his head. The land moves down to make the room and the sky stretches after it.
    const under = clear + 10;
    const spare = h - under - (MAN.h + 40) * p.s;
    const down = Math.max(0, under + Math.max(6, Math.min(cloudH * 0.72, spare)) - (p.y + MAN.y * p.s));
    const tall = 1920 * p.s * 1.07;
    const sky = art("splash-sky");
    if (sky) ctx.drawImage(sky, p.x - 0.035 * 1080 * p.s + drift(t, p), p.y - 0.035 * 1920 * p.s, 1080 * p.s * 1.07, tall + down);
    p.y += down;
    cloudY = Math.max(under + cloudH / 2, p.y + MAN.y * p.s - cloudH * 0.22);
  } else layer(ctx, "rain-sky", p, 1, drift(t, p), 1.07);
  if (full) rays(ctx, p.x + 690 * p.s, p.y + 1000 * p.s, 900 * p.s, t, 0.13);
  else {
    drawCloud(ctx, { x: p.x + 540 * p.s + Math.sin(t * 0.5) * 8, y: cloudY, width: 900 * p.s });
    if (!calm) rain.fall(75, dt, () => ({ x: p.x + (180 + Math.random() * 720) * p.s, y: p.y + 690 * p.s, floor: p.y + (1420 + Math.random() * 160) * p.s }), 0.8);
  }
  if (full) {
    // When the held sheep is full the cloud comes, white, behind his head, and the rain with it
    wet.v += ((level > 0.97 ? 1 : 0) - wet.v) * Math.min(1, dt * 1.6);
    if (wet.v > 0.02) {
      ctx.fillStyle = `rgba(16,84,150,${0.22 * wet.v})`;
      ctx.fillRect(0, 0, w, h);
      drawCloud(ctx, { x: w / 2 + (1 - wet.v) * -w + Math.sin(t * 0.5) * 6, y: cloudY, width: cloudW });
    }
  }
  layer(ctx, full ? "splash-land" : "rain-land", p);
  shepherd(f, p, level);
  if (!full) {
    rain.draw(ctx, dt, 0.8);
    rain.drawBits(ctx, dt, 0.8);
    return;
  }
  petals(ctx, w, h, t, 9);
  if (wet.v > 0.5 && !calm)
    rain.fall(110 * wet.v, dt, () => ({ x: w / 2 + (Math.random() - 0.5) * cloudW * 0.94, y: cloudY + cloudH * 0.42, floor: h * (0.76 + Math.random() * 0.22) }));
  rain.draw(ctx, dt);
  rain.drawBits(ctx, dt);
}

/** `under`: the last line of words lying on the picture. The splash keeps the cloud and his head below it. */
export function Scene({ id, percent = 0, className, under }: { id: SceneId; percent?: number; className?: string; under?: RefObject<HTMLElement | null> }) {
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
          const words = under?.current?.getBoundingClientRect();
          const box = words && el.getBoundingClientRect();
          // Words beside the picture, on a wide screen, need no room above him
          const clear = words && box && words.left < box.right ? words.bottom - box.top : 0;
          draw(id, f, rain, level, wet, clear);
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
