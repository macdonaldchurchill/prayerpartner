import { usePrayer } from "@/lib/store";

const patterns: Record<"tap" | "select" | "success" | "rain", number | number[]> = {
  tap: 12,
  select: [10, 30, 14],
  success: [18, 40, 22],
  rain: [24, 50, 24, 50, 70],
};

export function haptic(kind: keyof typeof patterns) {
  const { settings } = usePrayer.getState();
  if (!settings.haptics) return;
  if (typeof navigator === "undefined" || typeof navigator.vibrate !== "function") return;
  navigator.vibrate(patterns[kind]);
}
