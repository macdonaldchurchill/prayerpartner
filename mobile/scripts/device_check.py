#!/usr/bin/env python3
"""Uses the installed APK the way a person would, then proves the reminders ring with the app closed.
Run with one emulator or test phone connected: device_check.py path/to.apk out-folder"""
import re, subprocess, sys, time, pathlib, datetime as dt
import xml.etree.ElementTree as ET

APK, OUT = sys.argv[1], pathlib.Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)
PKG = "foundation.prayerpartner.app"


def adb(*a, check=True, binary=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=180)
    if check and r.returncode:
        raise SystemExit(f"adb {' '.join(a)}\n{r.stdout.decode()}{r.stderr.decode()}")
    return r.stdout if binary else r.stdout.decode(errors="replace")


def sh(cmd, check=False):
    return adb("shell", cmd, check=check)


def shot(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))


def nodes():
    for _ in range(4):
        if "dumped" in sh("uiautomator dump /sdcard/ui.xml 2>&1"):
            try:
                return list(ET.fromstring(sh("cat /sdcard/ui.xml")).iter("node"))
            except ET.ParseError:
                pass
        time.sleep(1)
    return []


def find(label, cls=None):
    for n in nodes():
        text = f"{n.get('text')} {n.get('content-desc')}".strip()
        if (label is None or label.lower() in text.lower()) and (cls is None or n.get("class", "").endswith(cls)):
            x0, y0, x1, y1 = map(int, re.findall(r"\d+", n.get("bounds")))
            if x1 > x0 and y1 > y0:
                return (x0 + x1) // 2, (y0 + y1) // 2
    return None


def wait(label, secs=40, cls=None):
    end = time.time() + secs
    while time.time() < end:
        at = find(label, cls)
        if at:
            return at
        time.sleep(1)
    shot("missing")
    raise SystemExit(f"FAIL: never saw {label or cls!r}. On screen: {[n.get('text') for n in nodes() if n.get('text')]}")


def tap(label, **k):
    x, y = wait(label, **k)
    sh(f"input tap {x} {y}")
    time.sleep(1.2)


def close_app():
    """Home, then end the process, the way Android does when it needs memory. Alarms must survive."""
    sh("input keyevent HOME")
    time.sleep(2)
    for _ in range(10):
        sh(f"am kill {PKG}")
        time.sleep(1)
        if not sh(f"pidof {PKG}").strip():
            return
    raise SystemExit("FAIL: could not close the app")


def ringing(title, secs):
    end = time.time() + secs
    while time.time() < end:
        if title in sh(f"dumpsys notification --noredact | grep -A40 'pkg={PKG}'"):
            return True
        time.sleep(1)
    return False


def ok(name, good):
    print(("PASS: " if good else "FAIL: ") + name, flush=True)
    if not good:
        shot("failed")
        (OUT / "alarms.txt").write_text(sh(f"dumpsys alarm | grep -B2 -A12 {PKG}"))
        (OUT / "log.txt").write_text(adb("logcat", "-d", "-t", "1500"))
        raise SystemExit(1)


def set_clock(hour, minute, second=0, days=0):
    now = dt.datetime.strptime(sh("date '+%Y-%m-%d %H:%M:%S'").strip(), "%Y-%m-%d %H:%M:%S")
    want = (now + dt.timedelta(days=days)).replace(hour=hour, minute=minute, second=second)
    sh("settings put global auto_time 0")
    ms = int(sh(f"date -d '{want:%Y-%m-%d %H:%M:%S}' +%s").strip()) * 1000
    print("clock:", sh(f"cmd alarm set-time {ms}").strip(), sh("date").strip())


# Slow test machines: the launcher may freeze while starting, and its message would cover the app.
sh("settings put global hide_error_dialogs 1")
sh("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS")
time.sleep(20)
adb("install", "-r", APK)
info = sh(f"dumpsys package {PKG}")
ok("asks for no internet permission", "android.permission.INTERNET" not in info)
sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
sh(f"appops set {PKG} SCHEDULE_EXACT_ALARM allow")
sh("cmd overlay enable com.android.internal.systemui.navbar.gestural")
set_clock(10, 0)

sh(f"am start -n {PKG}/.MainActivity")
wait("Get started", secs=90)
time.sleep(3)
shot("1-welcome")
tap("Get started")
shot("2-goal")
tap("Done")
tap("Remind me to pray")
wait("What are you praying for")
tap(None, cls="EditText")
sh("input text 'Peace%sat%shome'")
sh("input keyevent BACK")
time.sleep(1)
tap("Peace and Anxiety")
shot("3-request")
tap("Begin praying")
wait("This is what I am carrying")
time.sleep(1)
shot("4-prayer")
tap("Play")
time.sleep(4)
ok("the recorded voice plays", bool(re.search(r"state:started", sh(f"dumpsys audio | grep -E 'AudioPlaybackConfiguration.*state:started'"))) and find("Pause") is not None)
end = time.time() + 60
while time.time() < end and find("Your word says") is None:
    time.sleep(1)
ok("the pages turn with the voice", find("Your word says") is not None)
shot("4b-voice")
tap("Back")
tap("Home")
wait("0 of 3")
time.sleep(4)
shot("5-home")

tap("Settings")
wait("Test the ring")
shot("6-settings")
tap("Test the ring")
close_app()
ok("test ring, app closed", ringing("Your reminders work", 40))
sh("cmd statusbar expand-notifications")
time.sleep(2)
shot("7-test-ring")
sh("cmd statusbar collapse")

# A real prayer time, next morning, with the app still closed
set_clock(6, 59, 30, days=1)
time.sleep(3)
close_app()
ok("app is closed before the prayer time", not sh(f"pidof {PKG}").strip())
ok("rings at 7:00 with the app closed", ringing("Time for morning prayer", 90))
print("rang at", sh("date").strip())
sh("cmd statusbar expand-notifications")
time.sleep(2)
shot("8-morning-ring")

# Tapping it opens that prayer
tap("Time for morning prayer")
wait("This is what I am carrying", secs=60)
ok("a tap opens the morning prayer", True)
time.sleep(1)
shot("9-opened-from-ring")

# Phones restart
adb("reboot")
adb("wait-for-device")
for _ in range(120):
    if sh("getprop sys.boot_completed").strip() == "1":
        break
    time.sleep(2)
time.sleep(25)
sh("input keyevent 82")
set_clock(12, 59, 30)
ok("rings at 13:00 after a restart, app never opened", ringing("Time for afternoon prayer", 120))
sh("cmd statusbar expand-notifications")
time.sleep(2)
shot("10-after-restart")
crashes = adb("logcat", "-d", "-b", "crash")
ok("no crashes", PKG not in crashes)
print("ALL GOOD")
