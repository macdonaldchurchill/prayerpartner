import { art } from "./art";

/**
 * The painted sheep. The pictures give the look; this file gives the life:
 * water that rises inside the wool, hops, breath, and what each sheep wears.
 * World units: the sheep is about 350 wide and its feet stand on GROUND.
 */
export const GROUND = 436;
export const WATER = { light: "#a9dcf8", main: "#4aa8ea", deep: "#1f6fc4", drop: "#e6f4ff" };
const GOLD = "#fdbb2f";

export type Eyes = "open" | "blink" | "happy" | "sleep";
export type Pose = {
  /** 0 empty, 1 full */
  level: number;
  t?: number;
  slosh?: number;
  squash?: number;
  lift?: number;
  tuck?: number;
  /** leans the top of the sheep sideways, feet stay */
  sway?: number;
  eyes?: Eyes;
  sheep?: string;
  shadowOnly?: string;
  /** 0 to 1, moonlight */
  night?: number;
};

const SIZE = 350;
const TOP = 0.03; // top of the wool in the picture
const FEET = 0.985;
const LEGS = 0.83;

type Pad = { c: HTMLCanvasElement; x: CanvasRenderingContext2D };
const pads: Record<string, Pad> = {};
function pad(name: string, w: number, h = w): Pad {
  let p = pads[name];
  if (!p) {
    const c = document.createElement("canvas");
    p = pads[name] = { c, x: c.getContext("2d")! };
  }
  if (p.c.width !== w || p.c.height !== h) {
    p.c.width = w;
    p.c.height = h;
  }
  p.x.setTransform(1, 0, 0, 1, 0, 0);
  p.x.globalCompositeOperation = "source-over";
  p.x.globalAlpha = 1;
  p.x.clearRect(0, 0, w, h);
  return p;
}

/** Fills a picture mask with moving water. `y` is the surface, in pixels of the mask. */
export function water(mask: CanvasImageSource, w: number, h: number, y: number, t: number, slosh: number) {
  const { c, x } = pad("water", w, h);
  const wave = (phase: number, dy: number, speed: number) => {
    x.beginPath();
    x.moveTo(0, h);
    for (let i = 0; i <= 24; i++) {
      const px = (i / 24) * w;
      x.lineTo(px, y + dy + Math.sin(i * 0.42 + t * 2.1 * speed + phase) * slosh + Math.sin(i * 0.17 - t * 1.3 + phase) * slosh * 0.6);
    }
    x.lineTo(w, h);
    x.closePath();
  };
  x.fillStyle = WATER.light;
  wave(2.4, -h * 0.012, 0.8);
  x.fill();
  const g = x.createLinearGradient(0, y, 0, h);
  g.addColorStop(0, WATER.main);
  g.addColorStop(1, WATER.deep);
  x.fillStyle = g;
  wave(0, 0, 1);
  x.fill();
  x.fillStyle = "rgba(255,255,255,0.55)";
  for (let i = 0; i < 11; i++) {
    const p = (t * (0.09 + (i % 4) * 0.025) + i * 0.37) % 1;
    const by = h * 0.86 - p * (h * 0.86 - y);
    if (by < y + h * 0.02) continue;
    x.beginPath();
    x.arc(w * (0.12 + ((i * 53) % 70) / 100) + Math.sin(t * 2 + i) * w * 0.01, by, w * (0.005 + (i % 3) * 0.0035), 0, Math.PI * 2);
    x.fill();
  }
  x.globalCompositeOperation = "destination-in";
  x.drawImage(mask, 0, 0, w, h);
  return c;
}

/** Lays water over paint so the brush strokes still show through it. */
export function soak(x: CanvasRenderingContext2D, wet: HTMLCanvasElement, dx: number, dy: number, dw: number, dh: number) {
  x.save();
  x.globalCompositeOperation = "multiply";
  x.drawImage(wet, dx, dy, dw, dh);
  x.globalCompositeOperation = "source-over";
  x.globalAlpha *= 0.34;
  x.drawImage(wet, dx, dy, dw, dh);
  x.restore();
}

export function drawSheep(ctx: CanvasRenderingContext2D, pose: Pose) {
  const { level, t = 0, slosh = 3, squash = 0, lift = 0, tuck = 0, sway = 0, eyes = "open" } = pose;
  const face = art(eyes === "happy" ? "sheep-happy" : eyes === "open" ? "sheep-open" : "sheep-sleep");
  const mask = art("sheep-water");
  if (!face || !mask) return;
  const k = Math.hypot(ctx.getTransform().a, ctx.getTransform().b);
  const n = Math.max(96, Math.min(720, Math.round((SIZE * k) / 40) * 40));
  const extra = Math.round(n * 0.2); // room above the head for a crown or a cap
  const { c, x } = pad("sheep", n, n + extra);
  x.translate(0, extra);
  x.drawImage(face, 0, 0, n, n);
  if (pose.shadowOnly) {
    x.setTransform(1, 0, 0, 1, 0, 0);
    x.globalCompositeOperation = "source-in";
    x.fillStyle = pose.shadowOnly;
    x.fillRect(0, 0, n, n + extra);
  } else {
    if (level > 0.004) {
      const surface = n * (FEET + 0.01 - (FEET + 0.03 - TOP) * Math.min(1, level));
      soak(x, water(mask, n, n, surface, t, (slosh / SIZE) * n), 0, 0, n, n);
    }
    x.save();
    x.translate(n * 0.727, n * 0.288);
    x.rotate(-0.05);
    x.scale(n / 270, n / 270);
    x.lineCap = "round";
    x.lineJoin = "round";
    accessory(x, pose.sheep ?? "lamb", t);
    x.restore();
    if (pose.night) {
      x.globalCompositeOperation = "source-atop";
      x.fillStyle = `rgba(14,40,96,${0.42 * pose.night})`;
      x.fillRect(0, -extra, n, n + extra);
    }
  }

  // Draw in thin rows from the feet up, so it can lean, squash and tuck its legs like something soft.
  const rows = n > 200 ? 44 : 1;
  const wide = SIZE * (1 + squash * 0.5);
  const tall = SIZE * (1 - squash);
  let y = GROUND - lift + SIZE * (1 - FEET);
  const full = n + extra;
  for (let i = rows - 1; i >= 0; i--) {
    const sy = (i / rows) * full;
    const v = (sy - extra) / n;
    const dh = ((full / rows) * tall * (v > LEGS ? 1 - tuck * 0.42 : 1)) / n;
    y -= dh;
    const lean = sway * Math.pow(Math.max(0, 1 - v), 1.6);
    ctx.drawImage(c, 0, sy, n, full / rows, 200 - wide / 2 + lean, y, wide, dh + 0.7);
  }
}

/** wet: 0 white, 1 a dark rain cloud. fill: 0 to 1, the rain gathering from its base upwards while someone is still. */
export function drawCloud(
  ctx: CanvasRenderingContext2D,
  o: { x: number; y: number; width: number; wet: number; fill?: number; t?: number; alpha?: number },
) {
  const img = art("bigcloud");
  const rain = art("raincloud");
  if (!img || !rain) return;
  const h = (o.width * img.height) / img.width;
  const left = o.x - o.width / 2;
  const top = o.y - h / 2;
  ctx.save();
  ctx.globalAlpha *= o.alpha ?? 1;
  ctx.drawImage(img, left, top, o.width, h);
  if (o.wet > 0) {
    ctx.save();
    ctx.globalAlpha *= Math.min(1, o.wet);
    ctx.drawImage(rain, left, top, o.width, h);
    ctx.restore();
  }
  if (o.fill) {
    // The same cloud in rain colours, seen through a soft edge that climbs. No waterline, so it always looks like a cloud.
    const { c, x } = pad("cloud", img.width, img.height);
    const n = img.height;
    const edge = n * (1.3 - 1.7 * Math.min(1, o.fill)) + Math.sin((o.t ?? 0) * 0.8) * n * 0.015;
    const g = x.createLinearGradient(0, edge - n * 0.3, 0, edge + n * 0.3);
    g.addColorStop(0, "rgba(0,0,0,0)");
    g.addColorStop(0.5, "rgba(0,0,0,0.5)");
    g.addColorStop(1, "rgba(0,0,0,1)");
    x.fillStyle = g;
    x.fillRect(0, 0, img.width, n);
    x.globalCompositeOperation = "source-in";
    x.drawImage(rain, 0, 0, img.width, n);
    ctx.drawImage(c, left, top, o.width, h);
  }
  ctx.restore();
}

/** What makes each sheep in the flock itself. Drawn in the head's own space. */
function accessory(ctx: CanvasRenderingContext2D, id: string, t: number) {
  const star = (x: number, y: number, r: number, fill: string) => {
    ctx.fillStyle = fill;
    ctx.beginPath();
    for (let i = 0; i < 10; i++) {
      const a = -Math.PI / 2 + (i * Math.PI) / 5;
      const q = i % 2 ? r * 0.46 : r;
      ctx.lineTo(x + Math.cos(a) * q, y + Math.sin(a) * q);
    }
    ctx.closePath();
    ctx.fill();
  };
  const flower = (x: number, y: number, r: number, fill: string) => {
    ctx.fillStyle = fill;
    for (let i = 0; i < 5; i++) {
      const a = (i / 5) * Math.PI * 2 - Math.PI / 2;
      ctx.beginPath();
      ctx.arc(x + Math.cos(a) * r, y + Math.sin(a) * r, r * 0.72, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.fillStyle = GOLD;
    ctx.beginPath();
    ctx.arc(x, y, r * 0.6, 0, Math.PI * 2);
    ctx.fill();
  };
  const collar = (color: string) => {
    ctx.strokeStyle = color;
    ctx.lineWidth = 8;
    ctx.beginPath();
    ctx.arc(0, 8, 42, Math.PI * 0.22, Math.PI * 0.78);
    ctx.stroke();
  };
  switch (id) {
    case "bell": {
      collar("#eb5441");
      ctx.save();
      ctx.translate(0, 52);
      ctx.rotate(Math.sin(t * 3) * 0.12);
      ctx.fillStyle = GOLD;
      ctx.beginPath();
      ctx.moveTo(-13, 17);
      ctx.quadraticCurveTo(-11, -3, 0, -3);
      ctx.quadraticCurveTo(11, -3, 13, 17);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = "#7a5300";
      ctx.beginPath();
      ctx.arc(0, 19, 4, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
      break;
    }
    case "cloud": {
      const cloud = art("bigcloud");
      if (!cloud) break;
      ctx.shadowColor = "#5f9ee0";
      ctx.shadowBlur = 8;
      ctx.drawImage(cloud, -44, -112, 84, 47);
      ctx.shadowBlur = 0;
      break;
    }
    case "star":
      star(0, -52, 19, GOLD);
      break;
    case "sunrise": {
      ctx.fillStyle = GOLD;
      ctx.beginPath();
      ctx.arc(0, -64, 17, Math.PI, 0);
      ctx.fill();
      ctx.strokeStyle = GOLD;
      ctx.lineWidth = 5;
      for (let i = 0; i < 5; i++) {
        const a = Math.PI + (i + 0.5) * (Math.PI / 5);
        ctx.beginPath();
        ctx.moveTo(Math.cos(a) * 23, -64 + Math.sin(a) * 23);
        ctx.lineTo(Math.cos(a) * 32, -64 + Math.sin(a) * 32);
        ctx.stroke();
      }
      break;
    }
    case "night": {
      ctx.fillStyle = "#3d4a86";
      ctx.beginPath();
      ctx.moveTo(-36, -44);
      ctx.quadraticCurveTo(-24, -98, 14, -92);
      ctx.quadraticCurveTo(48, -86, 54, -52);
      ctx.quadraticCurveTo(38, -66, 34, -44);
      ctx.closePath();
      ctx.fill();
      ctx.strokeStyle = "#fffdf8";
      ctx.lineWidth = 11;
      ctx.beginPath();
      ctx.moveTo(-34, -42);
      ctx.quadraticCurveTo(0, -56, 34, -42);
      ctx.stroke();
      star(55, -46, 10, GOLD);
      break;
    }
    case "flower":
      flower(-27, -50, 8, "#ef8fa9");
      flower(0, -64, 9, "#fffdf8");
      flower(27, -50, 8, "#f58a2e");
      break;
    case "rain": {
      ctx.save();
      ctx.translate(-2, -48);
      ctx.rotate(0.12 + Math.sin(t * 1.4) * 0.03);
      ctx.strokeStyle = "#7a5300";
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.moveTo(0, 0);
      ctx.lineTo(0, -28);
      ctx.stroke();
      ctx.fillStyle = "#eb5441";
      ctx.beginPath();
      ctx.arc(0, -20, 40, Math.PI, 0);
      ctx.quadraticCurveTo(27, -28, 13.5, -20);
      ctx.quadraticCurveTo(0, -28, -13.5, -20);
      ctx.quadraticCurveTo(-27, -28, -40, -20);
      ctx.fill();
      ctx.restore();
      break;
    }
    case "leaf": {
      ctx.strokeStyle = "#5c8a3a";
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.moveTo(6, 27);
      ctx.quadraticCurveTo(28, 36, 48, 24);
      ctx.stroke();
      ctx.fillStyle = "#7fb24f";
      for (const [x, y, a] of [[24, 26, -0.5], [30, 38, 0.5], [40, 20, -0.6], [50, 25, 0]] as const) {
        ctx.beginPath();
        ctx.ellipse(x, y, 10, 4.6, a, 0, Math.PI * 2);
        ctx.fill();
      }
      break;
    }
    case "scarf": {
      collar("#eb5441");
      ctx.fillStyle = "#eb5441";
      ctx.beginPath();
      ctx.roundRect(8, 42, 17, 42, 5);
      ctx.fill();
      ctx.fillStyle = "#fffdf8";
      ctx.fillRect(8, 60, 17, 5);
      ctx.fillRect(8, 70, 17, 5);
      break;
    }
    case "shepherd": {
      ctx.fillStyle = "#fffdf8";
      ctx.beginPath();
      ctx.moveTo(-42, 12);
      ctx.quadraticCurveTo(-56, -72, 0, -78);
      ctx.quadraticCurveTo(56, -72, 42, 12);
      ctx.quadraticCurveTo(38, -36, 0, -38);
      ctx.quadraticCurveTo(-38, -36, -42, 12);
      ctx.fill();
      ctx.strokeStyle = "#d9c7a8";
      ctx.lineWidth = 3;
      ctx.stroke();
      ctx.strokeStyle = "#b5542f";
      ctx.lineWidth = 8;
      ctx.beginPath();
      ctx.moveTo(-40, -36);
      ctx.quadraticCurveTo(0, -58, 40, -36);
      ctx.stroke();
      break;
    }
    case "crown": {
      ctx.fillStyle = GOLD;
      ctx.beginPath();
      ctx.moveTo(-27, -58);
      ctx.lineTo(-31, -91);
      ctx.lineTo(-13, -76);
      ctx.lineTo(0, -98);
      ctx.lineTo(13, -76);
      ctx.lineTo(31, -91);
      ctx.lineTo(27, -58);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = "#eb5441";
      for (const x of [-15, 0, 15]) {
        ctx.beginPath();
        ctx.arc(x, -65, 3.6, 0, Math.PI * 2);
        ctx.fill();
      }
      break;
    }
  }
}
