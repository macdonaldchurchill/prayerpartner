export function speechSupported() {
  return typeof window !== "undefined" && "speechSynthesis" in window;
}

export function speak(text: string, onend?: () => void) {
  if (!speechSupported()) return;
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
  window.speechSynthesis.pause();
}

export function resumeSpeech() {
  if (!speechSupported()) return;
  window.speechSynthesis.resume();
}

export function stopSpeech() {
  if (!speechSupported()) return;
  window.speechSynthesis.cancel();
}
