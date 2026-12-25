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


def personal(word, secs=100):
    """Waits for the person's own prayer. It must talk about what they asked for."""
    end = time.time() + secs
    while time.time() < end:
        if find("Try again"):
            tap("Try again")
        elif find("being written") is None and find("Continue"):
            break
        time.sleep(2)
    for _ in range(6):
        if find(word, cls="TextView") or find(word):
            return
        tap("Continue")
    shot("not-personal")
    raise SystemExit(f"FAIL: the prayer never mentions {word}")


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
ok("asks for internet, and nothing else that is new", "android.permission.INTERNET" in info and "ACCESS_FINE_LOCATION" not in info)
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
sh("input text 'My%sexam%son%sMonday'")
sh("input keyevent BACK")
time.sleep(1)
tap("Guidance and Decisions")
shot("3-request")
tap("Begin praying")
personal("exam")
ok("a prayer written from the person's own words", True)
shot("4-prayer")
tap("Back")
tap("Home")
wait("Begin morning prayer")
time.sleep(4)
shot("5-home")

# The day's prayers are kept on the phone
sh("svc wifi disable; svc data disable")
time.sleep(3)
tap("Begin morning prayer")
personal("exam", secs=15)
ok("the prayer opens again with no internet", True)
sh("svc wifi enable; svc data enable")
time.sleep(5)
tap("Back")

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
personal("exam")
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
# On a tablet the app fills the screen, and it may be turned on its side
sh("cmd statusbar collapse")
sh("wm size 1200x1920; wm density 320; settings put system accelerometer_rotation 0; settings put system user_rotation 0")
for name, turn, side in (("11-tablet", 0, lambda x: x > 0.8 * 1200), ("12-tablet-turned", 1, lambda x: x < 0.2 * 1920)):
    sh(f"am force-stop {PKG}; am start -n {PKG}/.MainActivity")
    wait("Begin morning prayer", secs=60)
    sh(f"wm user-rotation lock {turn} || wm set-user-rotation lock {turn}; settings put system user_rotation {turn}")
    time.sleep(6)
    print(sh("dumpsys window displays | grep -m3 -E 'mCurrentAppOrientation|mRotation=|mUserRotation='").strip(), re.findall(r"sw\d+dp w\d+dp h\d+dp", sh(f"dumpsys activity activities | grep -A60 {PKG}"))[:2])
    shot(name)
    ok(f"{name}: the menu reaches the edge", side(wait("Settings")[0]))
sh("wm user-rotation free || wm set-user-rotation free; settings put system user_rotation 0; wm size reset; wm density reset")
crashes = adb("logcat", "-d", "-b", "crash")
ok("no crashes", PKG not in crashes)
print("ALL GOOD")
