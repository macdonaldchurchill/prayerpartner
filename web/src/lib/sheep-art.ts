/**
 * The Prayer Partner sheep, drawn in code. Nothing here is a picture file.
 * World units: 400 wide, the sheep stands on GROUND. Every pose is a pure function of its
 * inputs, so the same drawing serves the live scene, the flock, the calendar and the app icon.
 */

export const WORLD_W = 400;
export const WORLD_H = 470;
export const GROUND = 436;

export const WATER = { light: "#7cc8f0", main: "#3fa9e0", deep: "#2384c4" };
const WOOL = "#fffdf8";
const WOOL_EDGE = "#e2d5c2";
const SKIN = "#f3cfa4";
const SKIN_EDGE = "#dcae7c";
const LEG = "#b98658";
const INK = "#2b2320";
const GOLD = "#fdbb2f";

export type Eyes = "open" | "blink" | "happy" | "sleep";

export type Pose = {
  /** 0 empty, 1 full */
  level: number;
  t?: number;
  /** wave height in world units */
  slosh?: number;
  /** positive squashes, negative stretches */
  squash?: number;
  lift?: number;
  tuck?: number;
  tilt?: number;
  headDrop?: number;
  ear?: number;
  tail?: number;
  eyes?: Eyes;
  mouth?: "smile" | "open";
  sheep?: string;
  /** draw only a flat shape, for a sheep that is not earned yet */
  shadowOnly?: string;
};

type Circle = [x: number, y: number, r: number];

const BODY: Circle[] = (() => {
  const out: Circle[] = [];
  const n = 13;
  for (let i = 0; i < n; i++) {
    const a = (i / n) * Math.PI * 2 - 0.25;
    out.push([176 + Math.cos(a) * 98, 292 + Math.sin(a) * 62, 34 + (i % 3) * 3]);
  }
  return out;
})();
const KNOT: Circle[] = [[-27, -40, 19], [-9, -53, 21], [13, -53, 21], [29, -39, 18], [1, -38, 20]];
const LEGS = [
  { x: 112, far: true },
  { x: 222, far: true },
  { x: 138, far: false },
  { x: 250, far: false },
];
const TOP = 156;
const HEAD = { x: 294, y: 230 };

function blob(circles: Circle[], core?: [number, number, number, number]) {
  const p = new Path2D();
  for (const [x, y, r] of circles) {
    p.moveTo(x + r, y);
    p.arc(x, y, r, 0, Math.PI * 2);
  }
  if (core) {
    p.moveTo(core[0] + core[2], core[1]);
    p.ellipse(core[0], core[1], core[2], core[3], 0, 0, Math.PI * 2);
  }
  return p;
}

function legPath(x: number, tuck: number) {
  const p = new Path2D();
  const h = 88 - tuck * 24;
  p.roundRect(x - 12, GROUND - 88, 24, h, 11);
  return p;
}

function waterline(level: number) {
  return GROUND + 4 - (GROUND + 10 - TOP) * Math.max(0, Math.min(1, level));
}

function waterShape(y: number, t: number, slosh: number, phase: number) {
  const p = new Path2D();
  p.moveTo(-60, y);
  for (let x = -60; x <= 460; x += 10) {
    p.lineTo(x, y + Math.sin(x * 0.026 + t * 2.1 + phase) * slosh + Math.sin(x * 0.011 - t * 1.3 + phase) * slosh * 0.6);
  }
  p.lineTo(460, 700);
  p.lineTo(-60, 700);
  p.closePath();
  return p;
}

export function drawSheep(ctx: CanvasRenderingContext2D, pose: Pose) {
  const { level, t = 0, slosh = 3, squash = 0, lift = 0, tuck = 0, tilt = 0, headDrop = 0, ear = 0, tail = 0 } = pose;
  const eyes = pose.eyes ?? "open";
  const id = pose.sheep ?? "lamb";
  const flat = pose.shadowOnly;

  ctx.save();
  ctx.translate(200, GROUND - lift);
  ctx.scale(1 + squash * 0.5, 1 - squash);
  ctx.translate(-200, -GROUND);
  ctx.lineCap = "round";
  ctx.lineJoin = "round";

  const tailX = 60 + Math.sin(tail) * 5;
  const wool = blob([...BODY, [tailX, 262, 22], [tailX - 9, 250, 14]], [176, 292, 104, 72]);
  const y = waterline(level);
  const back = waterShape(y - 3, t * 0.8, slosh, 2.4);
  const front = waterShape(y, t, slosh, 0);

  const flood = (shape: Path2D, deep: boolean) => {
    if (level <= 0) return;
    ctx.save();
    ctx.clip(shape);
    ctx.fillStyle = WATER.light;
    ctx.fill(back);
    const g = ctx.createLinearGradient(0, y, 0, GROUND);
    g.addColorStop(0, deep ? WATER.deep : WATER.main);
    g.addColorStop(1, WATER.deep);
    ctx.fillStyle = g;
    ctx.fill(front);
    ctx.restore();
  };

  // Legs
  for (const leg of LEGS) {
    const shape = legPath(leg.x, tuck * (leg.far ? 0.7 : 1));
    ctx.fillStyle = flat ?? (leg.far ? "#a3744a" : LEG);
    ctx.fill(shape);
    if (!flat) flood(shape, true);
  }

  // Wool
  if (!flat) {
    ctx.strokeStyle = WOOL_EDGE;
    ctx.lineWidth = 7;
    ctx.stroke(wool);
  }
  ctx.fillStyle = flat ?? WOOL;
  ctx.fill(wool);
  if (!flat) {
    flood(wool, false);
    if (level > 0) bubbles(ctx, wool, y, t);
    curls(ctx, y);
  }

  // Head
  ctx.save();
  ctx.translate(HEAD.x, HEAD.y + headDrop);
  ctx.rotate(tilt);
  for (const side of [-1, 1]) {
    ctx.save();
    ctx.translate(side * 34, -10);
    ctx.rotate(side * (0.42 + ear));
    ctx.fillStyle = flat ?? SKIN_EDGE;
    ctx.beginPath();
    ctx.ellipse(side * 20, 0, 25, 13, 0, 0, Math.PI * 2);
    ctx.fill();
    if (!flat) {
      ctx.fillStyle = "#f7b9a6";
      ctx.beginPath();
      ctx.ellipse(side * 21, 1, 16, 7, 0, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();
  }
  const face = new Path2D();
  face.ellipse(0, 0, 38, 45, 0, 0, Math.PI * 2);
  if (!flat) {
    ctx.strokeStyle = SKIN_EDGE;
    ctx.lineWidth = 5;
    ctx.stroke(face);
  }
  ctx.fillStyle = flat ?? SKIN;
  ctx.fill(face);

  const knot = blob(KNOT);
  if (!flat) {
    ctx.strokeStyle = WOOL_EDGE;
    ctx.lineWidth = 6;
    ctx.stroke(knot);
  }
  ctx.fillStyle = flat ?? WOOL;
  ctx.fill(knot);
  if (!flat) {
    if (level > 0) {
      ctx.save();
      ctx.clip(knot);
      ctx.rotate(-tilt);
      ctx.translate(-HEAD.x, -HEAD.y - headDrop);
      ctx.fillStyle = WATER.light;
      ctx.fill(back);
      ctx.fillStyle = WATER.main;
      ctx.fill(front);
      ctx.restore();
    }
    features(ctx, eyes, pose.mouth ?? "smile");
    accessory(ctx, id, t);
  }
  ctx.restore();
  ctx.restore();
}

function bubbles(ctx: CanvasRenderingContext2D, shape: Path2D, surface: number, t: number) {
  ctx.save();
  ctx.clip(shape);
  ctx.fillStyle = "rgba(255,255,255,0.42)";
  for (let i = 0; i < 9; i++) {
    const p = (t * (0.09 + (i % 4) * 0.025) + i * 0.37) % 1;
    const by = 372 - p * (372 - surface);
    if (by < surface + 6) continue;
    ctx.beginPath();
    ctx.arc(74 + ((i * 53) % 210) + Math.sin(t * 2 + i) * 4, by, 2.2 + (i % 3) * 1.5, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.restore();
}

function curls(ctx: CanvasRenderingContext2D, surface: number) {
  const spots: [number, number][] = [[104, 262], [150, 240], [198, 252], [122, 304], [172, 292], [224, 306], [146, 336], [200, 340], [92, 330]];
  ctx.lineWidth = 4;
  for (const [x, y] of spots) {
    ctx.strokeStyle = y > surface ? "rgba(255,255,255,0.38)" : WOOL_EDGE;
    ctx.beginPath();
    ctx.arc(x, y, 9, Math.PI * 0.15, Math.PI * 0.95);
    ctx.stroke();
  }
}

function features(ctx: CanvasRenderingContext2D, eyes: Eyes, mouth: "smile" | "open") {
  ctx.fillStyle = "rgba(240,110,90,0.36)";
  for (const s of [-1, 1]) {
    ctx.beginPath();
    ctx.ellipse(s * 23, 11, 8, 5.5, 0, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.strokeStyle = INK;
  ctx.fillStyle = INK;
  ctx.lineWidth = 3.6;
  for (const s of [-1, 1]) {
    ctx.beginPath();
    if (eyes === "open") {
      ctx.ellipse(s * 15, -4, 5, 6.4, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.save();
      ctx.fillStyle = "#fff";
      ctx.beginPath();
      ctx.arc(s * 15 + 1.8, -6.6, 1.9, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    } else if (eyes === "happy") {
      ctx.arc(s * 15, -1, 7, Math.PI * 1.12, Math.PI * 1.88);
      ctx.stroke();
    } else if (eyes === "sleep") {
      ctx.arc(s * 15, -7, 7, Math.PI * 0.12, Math.PI * 0.88);
      ctx.stroke();
    } else {
      ctx.moveTo(s * 15 - 6, -4);
      ctx.lineTo(s * 15 + 6, -4);
      ctx.stroke();
    }
  }
  ctx.lineWidth = 2.8;
  ctx.beginPath();
  ctx.moveTo(-4.5, 14);
  ctx.quadraticCurveTo(0, 18.5, 4.5, 14);
  ctx.stroke();
  if (mouth === "open") {
    ctx.fillStyle = "#8f3a33";
    ctx.beginPath();
    ctx.moveTo(-9, 22);
    ctx.quadraticCurveTo(0, 41, 9, 22);
    ctx.closePath();
    ctx.fill();
  } else {
    ctx.beginPath();
    ctx.moveTo(-8, 23);
    ctx.quadraticCurveTo(-3.5, 29, 0, 23.5);
    ctx.quadraticCurveTo(3.5, 29, 8, 23);
    ctx.stroke();
  }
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
      const c = blob([[-20, -88, 13], [-4, -96, 17], [16, -90, 14], [0, -84, 15]]);
      ctx.strokeStyle = "#b9d9ea";
      ctx.lineWidth = 5;
      ctx.stroke(c);
      ctx.fillStyle = "#ffffff";
      ctx.fill(c);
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
      ctx.translate(2, -62);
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
      ctx.strokeStyle = WOOL_EDGE;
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

const CLOUD: Circle[] = [[-74, 10, 30], [-40, -14, 40], [8, -26, 48], [52, -8, 38], [82, 12, 28], [0, 14, 44], [-36, 18, 34], [44, 18, 32]];

/** wet: 0 white, 1 heavy. fill: water held inside, used while being still. */
export function drawCloud(
  ctx: CanvasRenderingContext2D,
  o: { x: number; y: number; scale: number; wet: number; fill?: number; t?: number; alpha?: number },
) {
  const shape = blob(CLOUD);
  ctx.save();
  ctx.globalAlpha *= o.alpha ?? 1;
  ctx.translate(o.x, o.y);
  ctx.scale(o.scale, o.scale);
  ctx.strokeStyle = o.wet > 0.5 ? "#8fb6cc" : "#d5e3ea";
  ctx.lineWidth = 7;
  ctx.stroke(shape);
  const g = ctx.createLinearGradient(0, -74, 0, 54);
  g.addColorStop(0, "#ffffff");
  g.addColorStop(1, o.wet > 0 ? mix("#eef5f8", "#93bbd2", o.wet) : "#eef5f8");
  ctx.fillStyle = g;
  ctx.fill(shape);
  if (o.fill) {
    ctx.clip(shape);
    const y = 58 - 136 * o.fill;
    ctx.fillStyle = WATER.light;
    ctx.fill(waterShape(y - 3, (o.t ?? 0) * 0.7, 2.5, 2));
    ctx.fillStyle = WATER.main;
    ctx.translate(-200, 0);
    ctx.fill(waterShape(y, (o.t ?? 0) * 0.9, 2.5, 0));
  }
  ctx.restore();
}

function mix(a: string, b: string, k: number) {
  const n = (h: string, i: number) => parseInt(h.slice(1 + i * 2, 3 + i * 2), 16);
  return `rgb(${[0, 1, 2].map((i) => Math.round(n(a, i) + (n(b, i) - n(a, i)) * k)).join(",")})`;
}

export function drawFlower(ctx: CanvasRenderingContext2D, x: number, y: number, grow: number, color: string, sway: number) {
  if (grow <= 0) return;
  ctx.save();
  ctx.translate(x, y);
  ctx.rotate(sway);
  ctx.scale(grow, grow);
  ctx.strokeStyle = "#6fa544";
  ctx.lineWidth = 4;
  ctx.lineCap = "round";
  ctx.beginPath();
  ctx.moveTo(0, 0);
  ctx.quadraticCurveTo(3, -14, 0, -27);
  ctx.stroke();
  ctx.fillStyle = "#7fb24f";
  ctx.beginPath();
  ctx.ellipse(8, -11, 8, 3.6, -0.5, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = color;
  for (let i = 0; i < 5; i++) {
    const a = (i / 5) * Math.PI * 2;
    ctx.beginPath();
    ctx.arc(Math.cos(a) * 6.5, -31 + Math.sin(a) * 6.5, 5, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.fillStyle = GOLD;
  ctx.beginPath();
  ctx.arc(0, -31, 4.2, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}
