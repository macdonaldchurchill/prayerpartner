import { usePrayer } from "@/lib/store";

/** Rain and one soft bell, made in the browser. No sound files. Call only after a tap. */
export function rainSound(seconds = 5) {
  if (!usePrayer.getState().settings.sound) return () => undefined;
  try {
    const ctx = new AudioContext();
    const noise = ctx.createBuffer(1, ctx.sampleRate * 2, ctx.sampleRate);
    const data = noise.getChannelData(0);
    for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
    const src = ctx.createBufferSource();
    src.buffer = noise;
    src.loop = true;
    const tone = ctx.createBiquadFilter();
    tone.type = "bandpass";
    tone.frequency.value = 2400;
    tone.Q.value = 0.4;
    const gain = ctx.createGain();
    const now = ctx.currentTime;
    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.exponentialRampToValueAtTime(0.045, now + 0.9);
    gain.gain.setValueAtTime(0.045, now + seconds - 1.6);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + seconds);
    src.connect(tone).connect(gain).connect(ctx.destination);
    src.start();
    src.stop(now + seconds);
    [523.25, 659.25, 783.99].forEach((f, i) => {
      const osc = ctx.createOscillator();
      const g = ctx.createGain();
      osc.frequency.value = f;
      const at = now + 0.1 + i * 0.16;
      g.gain.setValueAtTime(0.0001, at);
      g.gain.exponentialRampToValueAtTime(0.05, at + 0.03);
      g.gain.exponentialRampToValueAtTime(0.0001, at + 1.3);
      osc.connect(g).connect(ctx.destination);
      osc.start(at);
      osc.stop(at + 1.4);
    });
    src.onended = () => void ctx.close();
    return () => {
      if (ctx.state !== "closed") void ctx.close();
    };
  } catch {
    return () => undefined;
  }
}
