"""Makes the soft ambient loop used during stillness and personal prayer (Milestone 11).

The sound is produced entirely by this script (sine tones and low-passed noise), so it is
original to Prayer Helper with no third-party recording or licence. It loops seamlessly.

Usage: python3 -I tools/audio/make_ambient.py <output.ogg>   (needs numpy and ffmpeg)
"""
import subprocess
import sys
import tempfile
import wave

import numpy as np

RATE = 22050
SECONDS = 24  # every tone and slow swell below completes whole cycles in 24 s, so the loop is seamless

def main(out_path):
    t = np.arange(RATE * SECONDS) / RATE
    rng = np.random.default_rng(11)

    # A soft, open chord (A2, E3, A3, C#4, E4) with slow swells. Frequencies are multiples of 1/24 Hz.
    pad = np.zeros_like(t)
    for i, freq in enumerate([110.0, 165.0, 220.0, 277.125, 330.0]):
        freq = round(freq * SECONDS) / SECONDS
        swell_hz = (1 + i % 3) / SECONDS * 1.0
        swell = 0.6 + 0.4 * np.sin(2 * np.pi * swell_hz * t + i)
        pad += np.sin(2 * np.pi * freq * t + i * 0.7) * swell / (1 + 0.35 * i)

    # Gentle "air": noise smoothed with a moving average. The last second is cross-faded into the
    # first, so the loop joins without a click.
    n = len(t)
    noise = rng.standard_normal(n + RATE)
    air = np.convolve(noise, np.ones(180) / 180, mode="same")
    fade = np.linspace(0, 1, RATE)
    loop = air[:n].copy()
    loop[:RATE] = air[:RATE] * fade + air[n:n + RATE] * (1 - fade)
    air = loop * (0.5 / np.max(np.abs(loop)))

    mix = 0.55 * pad / np.max(np.abs(pad)) + 0.12 * air
    mix *= 0.6 / np.max(np.abs(mix))
    pcm = (mix * 32767).astype(np.int16)

    with tempfile.NamedTemporaryFile(suffix=".wav") as wav:
        with wave.open(wav.name, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes(pcm.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav.name, "-c:a", "libvorbis", "-q:a", "2", out_path], check=True)

if __name__ == "__main__":
    main(sys.argv[1])
