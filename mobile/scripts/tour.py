#!/usr/bin/env python3
"""Photographs every screen on phones and tablets of different sizes, with some history already in the app.
Needs a debug build: tour.py path/to-debug.apk out-folder [size ...]"""
import json, re, sys, time, datetime as dt
import phone
from phone import *

SIZES = {"phone": ("1080x2340", 420, 0), "small": ("720x1280", 320, 0), "tablet": ("1200x1920", 240, 0), "turned": ("1200x1920", 240, 1)}
phone.OUT = OUT = pathlib.Path(sys.argv[2])
wanted = sys.argv[3:] or list(SIZES)
turn = 0
wake()
adb("install", "-r", sys.argv[1])
allow()
set_clock(10, 0)
today = dt.date.fromisoformat(sh("date +%F").strip())
TEXT = "Lord, please help me find work so I can look after my children"
DAY = json.load(open(pathlib.Path(__file__).with_name("tour-day.json")))


def put(name, value):
    local = OUT / "put.json"
    local.write_text(json.dumps(value))
    adb("push", str(local), f"/data/local/tmp/{name}")
    sh(f"chmod 644 /data/local/tmp/{name}; run-as {PKG} mkdir -p files; run-as {PKG} cp /data/local/tmp/{name} files/{name}", check=True)


def seed(done=("",), look="sky", still=None, onboarded=True):
    rows = []
    for back in range(1, 9):
        d = today - dt.timedelta(days=back)
        for slot in ("morning", "afternoon", "night")[: 3 if back in (1, 2, 5, 6) else 2]:
            rows.append((d, slot))
    rows += [(today, s) for s in done if s]
    at = {"morning": "06:10", "afternoon": "12:20", "night": "20:05"}
    put("prayers.json", {
        "request": {"id": "r", "text": TEXT, "category": "provision", "createdAt": f"{today - dt.timedelta(days=8)}T06:00:00.000Z", "updatedAt": ""},
        "completions": [{"id": f"{d}{s}", "date": str(d), "slot": s, "completedAt": f"{d}T{at[s]}:00.000Z", "requestId": "r"} for d, s in rows],
        "settings": {"onboarded": onboarded, "appearance": look, "activeSheep": "lamb", "earned": ["lamb"]},
        "still": still,
    })
    put("partner.json", {"install": "tour", "days": {f"{today}|provision|{TEXT}": DAY, f"{today + dt.timedelta(days=1)}|provision|{TEXT}": DAY}, "used": []})


def turn_to(turn):
    sh(f"wm user-rotation lock {turn} || wm set-user-rotation lock {turn}; settings put system user_rotation {turn}")


def fresh(**k):
    sh(f"am force-stop {PKG}")
    seed(**k)
    start()
    if turn:
        time.sleep(2)
        turn_to(0)
        turn_to(turn)


def tab(label, which):
    """The menu and the settings share the word Prayer: `which` takes the highest or the lowest on the screen."""
    at = [tuple(map(int, re.findall(r"\d+", v.get("bounds")))) for v in nodes() if label in (v.get("text"), v.get("content-desc"))]
    x0, y0, x1, y1 = which(at, key=lambda b: b[1])
    sh(f"input tap {(x0 + x1) // 2} {(y0 + y1) // 2}")


for name in wanted:
    size, dpi, turn = SIZES[name]
    sh(f"am force-stop {PKG}; wm size {size}; wm density {dpi}; settings put system accelerometer_rotation 0")
    n = [0]

    def snap(what, wait_for=1.5):
        time.sleep(wait_for)
        n[0] += 1
        shot(f"{name}-{n[0]:02d}-{what}")

    sh(f"run-as {PKG} rm -rf files")
    start()
    time.sleep(4)
    turn_to(turn)
    wait("Get started", secs=60)
    snap("welcome", 6)
    tap("Get started"); snap("goal")
    tap("Done"); snap("remind", 2)
    fresh(done=("morning",))
    snap("splash", 2.2)
    wait("Begin afternoon prayer"); snap("home", 5)
    tab("Prayer", max); snap("prayer", 2)
    tap("Journey"); snap("journey", 2)
    tap("History"); snap("history")
    tap("Settings"); snap("settings")
    for name_of in ("Prayer", "Look", "Touch", "Private", "App"):
        tab(name_of, min)
        snap(f"settings-{name_of.lower()}", 1)
    tap("Home"); tap("Your flock"); snap("flock", 2)
    tap("Close"); tap("Change prayer request"); snap("request", 2)
    fresh(done=("morning",))
    tap("Begin afternoon prayer"); snap("opening", 2.5)
    seen = {"Opening Prayer"}
    for _ in range(14):
        tap("Continue")
        title = next((t for t in ("The Word", "Praise and Worship", "Meditation") if find(t)), None)
        if title:
            snap(title.split()[-1].lower(), 2)
            seen.add(title)
        if title == "Meditation":
            break
    fresh(done=("morning",), still={"slot": "afternoon", "date": str(today), "remainingMs": 90000, "running": False, "endsAt": None})
    tap("Begin afternoon prayer"); snap("meditation-later", 2)
    fresh(done=("morning", "afternoon"), still={"slot": "night", "date": str(today), "remainingMs": 2500, "running": False, "endsAt": None})
    tap("Begin night prayer"); snap("meditation-night", 1)
    tap("Resume")
    wait("Personal Prayer"); snap("personal", 2)
    for _ in range(6):
        tap("Continue")
        if find("Thanksgiving"):
            break
    snap("thanks", 2)
    while not find("Amen"):
        tap("Continue")
    tap("Amen")
    snap("amen", 0.5); snap("amen-full", 2)
    time.sleep(3)
    snap("pour", 1); snap("full", 3.5)
    wait("Pray with", secs=30); snap("gift", 1)
    fresh(done=("morning", "afternoon", "night"))
    wait("Celebrate today"); snap("home-full", 5)
    tap("Celebrate today"); snap("celebrate", 3)
    tap("Share"); snap("share", 4)
    sh("input keyevent BACK")
    fresh(done=("morning",), look="dusk")
    wait("Begin afternoon prayer"); snap("dusk-home", 5)
    tap("Settings"); snap("dusk-settings")
    tap("History"); snap("dusk-history")
    print(name, "frames:", " ".join(sh(f"dumpsys gfxinfo {PKG} | grep -E 'Janky|50th|90th|Total frames'").split()))
sh("wm user-rotation free || wm set-user-rotation free; settings put system user_rotation 0; wm size reset; wm density reset")
(OUT / "put.json").unlink(missing_ok=True)
crashes = adb("logcat", "-d", "-b", "crash")
(OUT / "crashes.txt").write_text(crashes)
ok("no crashes", PKG not in crashes)
