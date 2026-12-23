import { useEffect, useRef } from "react";
import { cn } from "@/lib/cn";
import { drawCloud, drawFlower, drawSheep, GROUND, WATER, WORLD_H, WORLD_W, type Eyes } from "@/lib/sheep-art";

/**
 * home:  the sheep stands with today's water in it. At 100 it rains and the sheep hops.
 * pour:  a cloud arrives and rains into the sheep, from `from` up to `percent`.
 * still: the sheep rests while the cloud above slowly fills. `cloud` is 0 to 1.
 */
type Props = {
  percent: number;
  mode?: "home" | "pour" | "still";
  from?: number;
  cloud?: number;
  sheep?: string;
  className?: string;
  label?: string;
  onLevel?: (percent: number) => void;
  onFull?: () => void;
  onTap?: () => void;
};

type Drop = { x: number; y: number; v: number; len: number; into: boolean };
type Splash = { x: number; y: number; vx: number; vy: number; life: number; r: number };

const HOP = 0.78;
const POUR_START = 0.9;
const POUR_LENGTH = 2.6;
const FLOWERS = [
  { x: 28, c: "#ef8fa9" }, { x: 72, c: "#fdbb2f" }, { x: 330, c: "#fffdf8" },
  { x: 366, c: "#ef8fa9" }, { x: -18, c: "#f58a2e" }, { x: 410, c: "#fdbb2f" },
];

const clamp = (n: number) => Math.max(0, Math.min(1, n));
const ease = (n: number) => 1 - Math.pow(1 - clamp(n), 3);

export function SheepScene({ percent, mode = "home", from, cloud = 0, sheep = "lamb", className, label, onLevel, onFull, onTap }: Props) {
  const canvas = useRef<HTMLCanvasElement>(null);
  const live = useRef({ percent, mode, cloud, sheep, onLevel, onFull });
  live.current = { percent, mode, cloud, sheep, onLevel, onFull };
  const poke = useRef<() => void>(() => undefined);
  const redraw = useRef<() => void>(() => undefined);
  const start = useRef(from ?? percent);

  useEffect(() => {
    const el = canvas.current;
    const ctx = el?.getContext("2d");
    if (!el || !ctx) return;
    const calm = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    let w = 0;
    let h = 0;
    let scale = 1;
    let raf = 0;
    let last = 0;
    let t = 0;
    let level = start.current / 100;
    let speed = 0;
    let slosh = 3;
    let hopAt = -1;
    let nextHop = 0.2;
    let hops = 0;
    let bloom = level >= 0.999 ? 1 : 0;
    let wasFull = level >= 0.999;
    let sent = -1;
    let wet = wasFull ? 1 : 0;
    let drops: Drop[] = [];
    let splashes: Splash[] = [];
    let owed = 0;

    const size = () => {
      const box = el.getBoundingClientRect();
      const dpr = Math.min(2.5, window.devicePixelRatio || 1);
      w = box.width;
      h = box.height;
      el.width = Math.max(1, Math.round(w * dpr));
      el.height = Math.max(1, Math.round(h * dpr));
      scale = Math.min(w / WORLD_W, h / WORLD_H) * dpr;
      if (calm) frame(0);
    };

    const splash = (x: number, y: number, n: number, power: number) => {
      if (splashes.length > 160) return;
      for (let i = 0; i < n; i++) {
        const a = Math.PI * (1.12 + Math.random() * 0.76);
        const v = power * (0.5 + Math.random() * 0.7);
        splashes.push({ x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v, life: 1, r: 1.6 + Math.random() * 2.6 });
      }
    };

    poke.current = () => {
      slosh = 13;
      if (hopAt < 0 && live.current.mode !== "still") hopAt = 0;
    };

    const frame = (dt: number) => {
      const now = live.current;
      t += dt;
      const goal = now.percent / 100;
      const pouring = now.mode === "pour" && t > POUR_START && t < POUR_START + POUR_LENGTH;

      // Water level
      if (calm) level = goal;
      else if (now.mode === "pour") {
        const p = clamp((t - POUR_START - 0.35) / POUR_LENGTH);
        level = start.current / 100 + (goal - start.current / 100) * (p * p * (3 - 2 * p));
      } else {
        speed += ((goal - level) * 26 - speed * 8.5) * dt;
        level += speed * dt;
        if (Math.abs(speed) > 0.02) slosh = Math.max(slosh, 8);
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
        slosh = 16;
        for (let i = 0; i < 26; i++) splash(80 + Math.random() * 230, 190 + Math.random() * 90, 1, 330);
        now.onFull?.();
      }
      if (!full) wasFull = false;
      slosh += ((pouring ? 7 : 3) - slosh) * Math.min(1, dt * 1.8);
      bloom = calm ? (full ? 1 : 0) : clamp(bloom + (full ? dt * 0.8 : -dt * 2));
      wet = calm ? (full ? 1 : 0) : clamp(wet + (full || pouring ? dt * 1.6 : -dt * 0.7));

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
        const height = full ? 54 : 24;
        if (p < 0.2) squash = Math.sin((p / 0.2) * Math.PI * 0.5) * 0.15;
        else if (p < 0.72) {
          const a = (p - 0.2) / 0.52;
          lift = Math.sin(a * Math.PI) * height;
          tuck = Math.sin(a * Math.PI);
          squash = -0.08 * Math.sin(a * Math.PI);
        } else squash = Math.sin(((p - 0.72) / 0.28) * Math.PI) * 0.14;
        if (before < 0.72 && p >= 0.72) {
          slosh = Math.max(slosh, full ? 12 : 9);
          if (full) {
            splash(120, GROUND, 6, 190);
            splash(250, GROUND, 6, 190);
          }
        }
        if (p >= 1) {
          hopAt = -1;
          hops += 1;
          // Three quick hops, then a rest, so it reads as joy and not as a loop.
          nextHop = hops % 3 === 0 ? 1.7 : 0.05;
        }
      }
      const breath = Math.sin(t * (now.mode === "still" ? 1.1 : 1.9)) * (now.mode === "still" ? 0.014 : 0.009);

      // View: sheep sits at the bottom, sky fills whatever room is left
      const cw = el.width;
      const ch = el.height;
      const left = (WORLD_W - cw / scale) / 2;
      const top = WORLD_H - ch / scale;
      ctx.setTransform(1, 0, 0, 1, 0, 0);
      ctx.clearRect(0, 0, cw, ch);
      ctx.setTransform(scale, 0, 0, scale, -left * scale, -top * scale);
      const right = left + cw / scale;

      // Ground
      const ground = 1 - lift / 130;
      if (bloom > 0) {
        ctx.fillStyle = "rgba(63,169,224,0.22)";
        ctx.beginPath();
        ctx.ellipse(186, GROUND + 4, 178 * ease(bloom), 17 * ease(bloom), 0, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.fillStyle = "rgba(90,60,30,0.13)";
      ctx.beginPath();
      ctx.ellipse(184, GROUND + 2, 122 * ground, 11 * ground, 0, 0, Math.PI * 2);
      ctx.fill();
      FLOWERS.forEach((f, i) => drawFlower(ctx, f.x, GROUND + 6 + (i % 2) * 8, ease(bloom * 1.7 - i * 0.12), f.c, Math.sin(t * 1.5 + i) * 0.07));

      const cloudY = Math.max(top + 84, 62 + Math.min(0, top) * 0.55);
      // Rain
      const rate = calm ? 0 : full ? 95 : pouring ? 80 : 0;
      owed += rate * dt;
      while (owed >= 1) {
        owed -= 1;
        const into = pouring && !full;
        const x = into ? 92 + Math.random() * 168 : left + Math.random() * (right - left);
        drops.push({ x, y: into ? cloudY + 34 : top - 20, v: 520 + Math.random() * 180, len: 13 + Math.random() * 10, into });
      }
      ctx.strokeStyle = WATER.main;
      ctx.lineCap = "round";
      ctx.lineWidth = 3.4;
      drops = drops.filter((d) => {
        d.y += d.v * dt;
        d.v += 480 * dt;
        const floor = d.into ? 226 + Math.abs(d.x - 176) * 0.22 : GROUND + 8 + ((d.x * 7) % 18);
        if (d.y >= floor) {
          if (Math.random() < 0.5) splash(d.x, floor, 2, 95);
          if (d.into) slosh = Math.min(9, slosh + 0.25);
          return false;
        }
        ctx.globalAlpha = 0.72;
        ctx.beginPath();
        ctx.moveTo(d.x, d.y - d.len);
        ctx.lineTo(d.x, d.y);
        ctx.stroke();
        return true;
      });
      if (calm && full) {
        ctx.globalAlpha = 0.6;
        for (let i = 0; i < 26; i++) {
          const x = left + (((i * 61) % 100) / 100) * (right - left);
          const y = cloudY + 50 + ((i * 89) % 300);
          ctx.beginPath();
          ctx.moveTo(x, y);
          ctx.lineTo(x, y + 14);
          ctx.stroke();
        }
      }
      ctx.globalAlpha = 1;

      // Cloud
      if (now.mode === "still") {
        drawCloud(ctx, { x: 196 + Math.sin(t * 0.35) * 6, y: cloudY, scale: 0.92 + now.cloud * 0.14, wet: 0, fill: now.cloud, t });
      } else if (now.mode === "pour" || full) {
        const arrive = calm || (now.mode === "home" && start.current >= 100) ? 1 : ease(now.mode === "pour" ? t / 0.9 : wet);
        drawCloud(ctx, { x: 176 + (1 - arrive) * -340 + Math.sin(t * 0.5) * 7, y: cloudY, scale: 1.05, wet: 0.25 + wet * 0.75 });
      } else {
        drawCloud(ctx, { x: 92 + Math.sin(t * 0.17) * 34, y: cloudY - 8, scale: 0.42, wet: 0, alpha: 0.9 });
        drawCloud(ctx, { x: 318 + Math.sin(t * 0.13 + 2) * 26, y: cloudY + 18, scale: 0.28, wet: 0, alpha: 0.7 });
      }

      // Sheep
      let eyes: Eyes = "open";
      if (now.mode === "still") eyes = "sleep";
      else if (full || hopAt >= 0 || pouring) eyes = "happy";
      else if (t % 4.2 > 4.05) eyes = "blink";
      drawSheep(ctx, {
        level,
        t,
        slosh: calm ? 2 : slosh,
        squash: squash + breath,
        lift,
        tuck,
        tilt: now.mode === "still" ? 0.1 : Math.sin(t * 0.8) * 0.035 + (full ? Math.sin(t * 5) * 0.045 : 0),
        headDrop: now.mode === "still" ? 13 + Math.sin(t * 1.1) * 2 : -tuck * 7,
        ear: Math.sin(t * 1.3) * 0.05 - tuck * 0.55 + (t % 6.5 < 0.35 ? Math.sin(t * 34) * 0.16 : 0),
        tail: t * (full ? 15 : now.mode === "still" ? 0.6 : 3.2),
        eyes,
        mouth: full || (pouring && level > 0.05) ? "open" : "smile",
        sheep: now.sheep,
      });

      // Splashes
      ctx.fillStyle = WATER.main;
      splashes = splashes.filter((s) => {
        s.life -= dt * 1.7;
        s.vy += 760 * dt;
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
    };

    const loop = (ms: number) => {
      const dt = last ? Math.min(0.05, (ms - last) / 1000) : 0.016;
      last = ms;
      frame(dt);
      raf = requestAnimationFrame(loop);
    };

    const watch = new ResizeObserver(size);
    watch.observe(el);
    size();
    redraw.current = () => {
      if (calm) frame(0);
    };
    if (!calm) raf = requestAnimationFrame(loop);
    return () => {
      watch.disconnect();
      cancelAnimationFrame(raf);
    };
  }, []);

  useEffect(() => {
    redraw.current();
  }, [percent, cloud, sheep, mode]);

  const art = <canvas ref={canvas} className="block h-full w-full" role="img" aria-label={label ?? `Your sheep is ${percent} percent full`} />;
  if (!onTap) return <div className={cn("h-full w-full", className)}>{art}</div>;
  return (
    <button
      type="button"
      className={cn("block h-full w-full outline-offset-[-2px]", className)}
      onClick={() => {
        poke.current();
        onTap();
      }}
    >
      {art}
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
    const draw = () => {
      const box = el.getBoundingClientRect();
      const dpr = Math.min(3, window.devicePixelRatio || 1);
      el.width = Math.max(1, Math.round(box.width * dpr));
      el.height = Math.max(1, Math.round(box.height * dpr));
      // Crop to the sheep: x 25..365, y 95..445
      const s = Math.min(el.width / 340, el.height / 350);
      ctx.setTransform(s, 0, 0, s, el.width / 2 - 195 * s, el.height - 445 * s);
      const line = getComputedStyle(el).getPropertyValue("--color-line").trim() || "#e6ddd0";
      drawSheep(ctx, { level: percent / 100, t: 1, sheep, eyes: percent >= 100 ? "happy" : "open", shadowOnly: locked ? line : undefined });
    };
    draw();
    const watch = new ResizeObserver(draw);
    watch.observe(el);
    return () => watch.disconnect();
  }, [sheep, percent, locked]);
  return <canvas ref={ref} aria-hidden="true" className={cn("block h-full w-full", className)} />;
}
