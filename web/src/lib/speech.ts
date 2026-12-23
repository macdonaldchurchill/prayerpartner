import { native, onNative } from "@/lib/native";

let ended: (() => void) | undefined;
if (native) onNative("speech-end", () => ended?.());

export function speechSupported() {
  if (native) return true;
  return typeof window !== "undefined" && "speechSynthesis" in window;
}

export function speak(text: string, onend?: () => void) {
  if (!speechSupported()) return;
  if (native) {
    ended = onend;
    native.speak(text.replace(/\s+/g, " ").trim());
    return;
  }
  window.speechSynthesis.cancel();
  const utter = new SpeechSynthesisUtterance(text.replace(/\s+/g, " ").trim());
  utter.rate = 0.92;
  utter.pitch = 1;
  utter.onend = () => {
    onend?.();
  };
  window.speechSynthesis.speak(utter);
}

export function pauseSpeech() {
  if (!speechSupported()) return;
  if (native) return native.pauseSpeech();
  window.speechSynthesis.pause();
}

export function resumeSpeech() {
  if (!speechSupported()) return;
  if (native) return native.resumeSpeech();
  window.speechSynthesis.resume();
}

export function stopSpeech() {
  if (!speechSupported()) return;
  if (native) return native.stopSpeech();
  window.speechSynthesis.cancel();
}
