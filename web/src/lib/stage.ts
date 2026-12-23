import { art, type ArtName } from "./art";
import { WATER } from "./sheep-art";

/** Small pieces every moving picture shares: the canvas loop, backgrounds, rain, petals, stars and light. */
export type Frame = { ctx: CanvasRenderingContext2D; w: number; h: number; t: number; dt: number; calm: boolean };

export function runCanvas(el: HTMLCanvasElement, draw: (f: Frame) => void) {
  const ctx = el.getContext("2d");
  if (!ctx) return { redraw: () => undefined, stop: () => undefined };
  const calm = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  let w = 0;
  let h = 0;
  let dpr = 1;
  let raf = 0;
  let last = 0;
  let t = 0;
  const frame = (dt: number) => {
    if (!w || !h) return;
    t += dt;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.globalAlpha = 1;
    ctx.clearRect(0, 0, w, h);
    draw({ ctx, w, h, t, dt, calm });
  };
  const size = () => {
    const box = el.getBoundingClientRect();
    dpr = Math.min(2, window.devicePixelRatio || 1);
    w = box.width;
    h = box.height;
    el.width = Math.max(1, Math.round(w * dpr));
    el.height = Math.max(1, Math.round(h * dpr));
    frame(0);
  };
  const loop = (ms: number) => {
    frame(last ? Math.min(0.05, (ms - last) / 1000) : 0.016);
    last = ms;
    raf = requestAnimationFrame(loop);
  };
  const watch = new ResizeObserver(size);
  watch.observe(el);
  size();
  if (!calm) raf = requestAnimationFrame(loop);
  return {
    redraw: () => frame(0),
    stop: () => {
      watch.disconnect();
      cancelAnimationFrame(raf);
    },
  };
}

/** Where a 1080 x 1920 painting sits on the canvas: `s` scale, `x`/`y` offset. */
export type Place = { s: number; x: number; y: number };

/** Shows at least `width` x `height` of the painting around (cx, cy), and never past its edges. */
export function place(w: number, h: number, cx: number, cy: number, width: number, height: number, zoom = 1): Place {
  const s = Math.max(Math.min(w / width, h / height) * zoom, w / 1080, h / 1920);
  const clamp = (v: number, size: number, full: number) => Math.min(0, Math.max(size - full * s, v));
  return { s, x: clamp(w / 2 - cx * s, w, 1080), y: clamp(h / 2 - cy * s, h, 1920) };
}

export function layer(ctx: CanvasRenderingContext2D, name: ArtName, p: Place, alpha = 1, dx = 0, grow = 1) {
  const img = art(name);
  if (!img || alpha <= 0) return;
  ctx.globalAlpha = alpha;
  const w = 1080 * p.s * grow;
  const h = 1920 * p.s * grow;
  ctx.drawImage(img, p.x - (w - 1080 * p.s) / 2 + dx, p.y - (h - 1920 * p.s) / 2, w, h);
  ctx.globalAlpha = 1;
}

/** The sky slides slowly behind the still hills. */
export const drift = (t: number, p: Place) => Math.sin(t * 0.11) * 26 * p.s;

export function rays(ctx: CanvasRenderingContext2D, x: number, y: number, r: number, t: number, alpha: number, color = "255,244,200") {
  ctx.save();
  ctx.translate(x, y);
  ctx.globalCompositeOperation = "lighter";
  for (let i = 0; i < 9; i++) {
    const a = (i / 9) * Math.PI * 2 + t * 0.045;
    const spread = 0.09 + 0.05 * Math.sin(t * 0.7 + i * 1.7);
    const g = ctx.createRadialGradient(0, 0, 0, 0, 0, r);
    g.addColorStop(0, `rgba(${color},${alpha})`);
    g.addColorStop(1, `rgba(${color},0)`);
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.moveTo(0, 0);
    ctx.arc(0, 0, r, a - spread, a + spread);
    ctx.closePath();
    ctx.fill();
  }
  ctx.restore();
}

export function petals(ctx: CanvasRenderingContext2D, w: number, h: number, t: number, count: number, up = false) {
  for (let i = 0; i < count; i++) {
    const p = (t * (0.045 + (i % 5) * 0.012) + i * 0.618) % 1;
    const x = ((i * 0.381 + p * 0.45) % 1.1) * w + Math.sin(t * 1.1 + i * 2) * 14;
    const y = (up ? 1 - p : p) * h * 1.1 - h * 0.05;
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(t * 0.9 + i);
    ctx.scale(1, 0.45 + 0.4 * Math.sin(t * 2 + i));
    ctx.globalAlpha = Math.sin(p * Math.PI) * 0.9;
    ctx.fillStyle = i % 3 ? "#ffffff" : "#ffe9b0";
    ctx.beginPath();
    ctx.ellipse(0, 0, 5.5, 3.6, 0, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();
  }
}

export function stars(ctx: CanvasRenderingContext2D, w: number, h: number, t: number) {
  for (let i = 0; i < 70; i++) {
    const x = ((i * 0.6180339) % 1) * w;
    const y = Math.pow((i * 0.7548776) % 1, 1.3) * h;
    ctx.globalAlpha = (0.45 + 0.4 * Math.sin(t * (0.8 + (i % 5) * 0.3) + i)) * (1 - y / h);
    ctx.fillStyle = "#fff";
    ctx.beginPath();
    ctx.arc(x, y, 0.8 + (i % 4) * 0.45, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.globalAlpha = 1;
}

export function fireflies(ctx: CanvasRenderingContext2D, w: number, top: number, h: number, t: number) {
  ctx.save();
  ctx.globalCompositeOperation = "lighter";
  for (let i = 0; i < 12; i++) {
    const x = ((i * 0.618) % 1) * w + Math.sin(t * 0.5 + i * 2) * 26;
    const y = top + ((i * 0.37) % 1) * (h - top) + Math.cos(t * 0.6 + i) * 16;
    const glow = Math.max(0, Math.sin(t * 1.2 + i * 1.9));
    const g = ctx.createRadialGradient(x, y, 0, x, y, 9);
    g.addColorStop(0, `rgba(255,232,140,${0.9 * glow})`);
    g.addColorStop(1, "rgba(255,232,140,0)");
    ctx.fillStyle = g;
    ctx.fillRect(x - 9, y - 9, 18, 18);
  }
  ctx.restore();
}

type Drop = { x: number; y: number; v: number; len: number; floor: number; into: boolean };
type Splash = { x: number; y: number; vx: number; vy: number; life: number; r: number };

/** Rain and splashes in whatever units the caller draws in. `unit` is one world unit in those units. */
export class Rain {
  drops: Drop[] = [];
  bits: Splash[] = [];
  private owed = 0;
  splash(x: number, y: number, n: number, power: number, unit = 1) {
    if (this.bits.length > 170) return;
    for (let i = 0; i < n; i++) {
      const a = Math.PI * (1.12 + Math.random() * 0.76);
      const v = power * unit * (0.5 + Math.random() * 0.7);
      this.bits.push({ x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v, life: 1, r: (1.4 + Math.random() * 2.4) * unit });
    }
  }
  fall(rate: number, dt: number, make: () => { x: number; y: number; floor: number; into?: boolean }, unit = 1) {
    this.owed += rate * dt;
    while (this.owed >= 1) {
      this.owed -= 1;
      this.drops.push({ into: false, ...make(), v: (520 + Math.random() * 180) * unit, len: (13 + Math.random() * 11) * unit });
    }
  }
  draw(ctx: CanvasRenderingContext2D, dt: number, unit = 1, onLand?: (d: Drop) => void) {
    ctx.strokeStyle = WATER.drop;
    ctx.lineCap = "round";
    ctx.lineWidth = 2.6 * unit;
    ctx.globalAlpha = 0.85;
    ctx.beginPath();
    this.drops = this.drops.filter((d) => {
      d.y += d.v * dt;
      d.v += 480 * unit * dt;
      if (d.y >= d.floor) {
        if (Math.random() < 0.5) this.splash(d.x, d.floor, 2, 95, unit);
        onLand?.(d);
        return false;
      }
      ctx.moveTo(d.x, d.y - d.len);
      ctx.lineTo(d.x, d.y);
      return true;
    });
    ctx.stroke();
    ctx.globalAlpha = 1;
  }
  drawBits(ctx: CanvasRenderingContext2D, dt: number, unit = 1) {
    ctx.fillStyle = WATER.drop;
    this.bits = this.bits.filter((s) => {
      s.life -= dt * 1.7;
      s.vy += 760 * unit * dt;
      s.x += s.vx * dt;
      s.y += s.vy * dt;
      if (s.life <= 0) return false;
      ctx.globalAlpha = Math.min(1, s.life * 1.5);
      ctx.beginPath();
      ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2);
      ctx.fill();
      return true;
    });
    ctx.globalAlpha = 1;
  }
}
