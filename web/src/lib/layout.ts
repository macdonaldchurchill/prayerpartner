import { useSyncExternalStore } from "react";

/**
 * Fits the app to any screen. Everything is sized in rem, so changing the base size grows the whole app together.
 * Upright: one column across the full width. Wide (a turned tablet, a computer): the picture on one half, the words on the other.
 */
let wide = false;
let rem = 16;
let last = { w: 0, h: 0 };
const watchers = new Set<() => void>();
const between = (low: number, n: number, high: number) => Math.min(high, Math.max(low, n));

export function measure(w: number, h: number) {
  const isWide = w >= 640 && w > h * 1.05;
  if (isWide) return { wide: true, rem: between(13.5, Math.min(w * 0.0155, h * 0.022), 26) };
  return { wide: false, rem: w >= 520 ? between(16, Math.min(w / 420, h / 860) * 16, 30) : 16 };
}

function fit() {
  const w = window.innerWidth;
  const h = window.innerHeight;
  // The keyboard takes height away while someone types. That must not turn the page around.
  const typing = /^(INPUT|TEXTAREA)$/.test(document.activeElement?.tagName ?? "");
  if (typing && w === last.w && h < last.h) return;
  last = { w, h };
  const next = measure(w, h);
  const root = document.documentElement;
  rem = next.rem;
  root.style.fontSize = rem === 16 ? "" : `${rem.toFixed(2)}px`;
  root.toggleAttribute("data-wide", next.wide);
  if (next.wide !== wide) {
    wide = next.wide;
    watchers.forEach((tell) => tell());
  }
}

export function startLayout() {
  fit();
  window.addEventListener("resize", fit);
  document.addEventListener("focusout", () => window.setTimeout(fit, 350));
}

export const inRem = (px: number) => (px * rem) / 16;
export const isWide = () => wide;
export const useWide = () =>
  useSyncExternalStore(
    (tell) => {
      watchers.add(tell);
      return () => watchers.delete(tell);
    },
    () => wide,
  );
