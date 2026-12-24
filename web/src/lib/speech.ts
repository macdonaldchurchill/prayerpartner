import { native } from "@/lib/native";
import { clipId } from "@/lib/voice";

/**
 * The natural voice. Every line was recorded once and ships with the app: no AI runs here,
 * nothing is sent anywhere, and it costs nothing however many people listen.
 */
type Listener = { onLine?: (index: number) => void; onPause?: () => void; onEnd?: () => void };

// Safari only lets a sound start inside the tap itself, so this moment of silence opens the way for the voice.
const SILENCE = "data:audio/wav;base64,UklGRiQAAABXQVZFZm10IBAAAAABAAEAQB8AAIA+AAACABAAZGF0YQAAAAA=";

let player: HTMLAudioElement | undefined;
let turn = 0;
let listener: Listener = {};

async function load(line: string) {
  const res = await fetch(`./voice/${clipId(line)}.mp3`);
  if (!res.ok) throw new Error("missing recording");
  return URL.createObjectURL(await res.blob());
}

export function speak(lines: string[], next: Listener = {}, from = 0) {
  const mine = ++turn;
  listener = next;
  player ??= new Audio();
  const audio = player;
  audio.onended = audio.onpause = null;
  audio.src = SILENCE;
  void audio.play().catch(() => undefined);
  const finish = () => {
    if (mine === turn) listener.onEnd?.();
  };
  const say = async (index: number, ready: Promise<string>): Promise<void> => {
    const url = await ready;
    if (mine !== turn) return URL.revokeObjectURL(url);
    const after = index + 1 < lines.length ? load(lines[index + 1]) : undefined;
    after?.catch(() => undefined);
    audio.onpause = null;
    audio.src = url;
    audio.onended = () => {
      URL.revokeObjectURL(url);
      if (mine !== turn) return;
      if (after) say(index + 1, after).catch(finish);
      else finish();
    };
    listener.onLine?.(index);
    await audio.play();
    // A phone call or another app can stop the sound too, and the button should show it.
    audio.onpause = () => {
      if (mine === turn && !audio.ended) listener.onPause?.();
    };
  };
  if (from < lines.length) say(from, load(lines[from])).catch(finish);
}

export function pauseSpeech() {
  player?.pause();
}

export function resumeSpeech() {
  void player?.play().catch(() => undefined);
}

export function stopSpeech() {
  turn++;
  if (!player) return;
  player.onended = player.onpause = null;
  player.pause();
}

// In the Android app there is no button in sight once the app is left, so the voice waits.
if (native) document.addEventListener("visibilitychange", () => document.hidden && pauseSpeech());
