#!/usr/bin/env python3
"""Records every line the app can read aloud, once, in the voice the owner chose (Kokoro "Heart", Apache 2.0, free to use).
Only new or changed lines are recorded; recordings no longer used are removed. Needs ffmpeg and: pip install kokoro-onnx soundfile
Model files (kokoro-v1.0.onnx, voices-v1.0.bin): https://github.com/thewh1teagle/kokoro-onnx/releases/tag/model-files-v1.0
Run: python3 scripts/voice.py path/to/model-folder"""
import json, pathlib, re, subprocess, sys, tempfile
import numpy as np, soundfile as sf
from kokoro_onnx import Kokoro

WEB = pathlib.Path(__file__).resolve().parent.parent
OUT = WEB / "public/voice"
MODEL = pathlib.Path(sys.argv[1])
VOICE, SPEED = "af_heart", 0.86
ROOM = 7.0  # seconds of quiet for the person to say their own request


def spoken(t):
    """Writes a line the way it should be said."""
    t = re.sub(r"(\d+):(\d+)–(\d+)", r"\1, verses \2 to \3", t)
    t = re.sub(r"(\d+):(\d+)", r"\1, verse \2", t)
    for n, w in (("1", "First"), ("2", "Second")):
        t = re.sub(rf"\b{n} (Peter|John|Corinthians|Thessalonians)", rf"{w} \1", t)
    t = t.replace("‘", "").replace("“", "").replace("”", "").replace("’Twas", "Twas").replace("’ ", " ").replace("’,", ",").replace("’", "'")
    return re.sub(r"\bhast\b", "hassed", t)  # otherwise it is read as "haste"


def main():
    plan = json.loads(subprocess.check_output(["node", "--experimental-strip-types", "--no-warnings", "scripts/voice-lines.ts", "--print"], cwd=WEB))
    keep = {f"{l['id']}.mp3" for l in plan["lines"]}
    OUT.mkdir(exist_ok=True)
    for f in OUT.glob("*.mp3"):
        if f.name not in keep:
            f.unlink()
    todo = [l for l in plan["lines"] if not (OUT / f"{l['id']}.mp3").exists()]
    k = Kokoro(str(MODEL / "kokoro-v1.0.onnx"), str(MODEL / "voices-v1.0.bin")) if todo else None
    for n, line in enumerate(todo, 1):
        parts = [p for p in re.split(r"(?<=[.!?])\s+", spoken(line["text"])) if p]
        sound = []
        for p in parts:
            a, sr = k.create(p, voice=VOICE, speed=SPEED, lang="en-us")
            loud = np.flatnonzero(np.abs(a) > 0.004)
            sound += [a[max(0, loud[0] - 480): loud[-1] + 1200], np.zeros(int(sr * 0.42))]
        sound[-1] = np.zeros(int(sr * (ROOM if line["text"] == plan["room"] else 0.9)))
        with tempfile.NamedTemporaryFile(suffix=".wav") as w:
            sf.write(w.name, np.concatenate(sound), sr)
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", w.name, "-af", "volume=2.2dB,alimiter=limit=0.89", "-ac", "1", "-ar", "24000", "-c:a", "libmp3lame", "-b:a", "40k", str(OUT / f"{line['id']}.mp3")], check=True)
        print(f"{n}/{len(todo)} {line['text'][:60]}", flush=True)


main()
