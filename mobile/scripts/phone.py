"""Small tools for using a phone or an emulator the way a person would. Used by device_check.py and tour.py."""
import re, subprocess, time, pathlib, datetime as dt
import xml.etree.ElementTree as ET

PKG = "foundation.prayerpartner.app"
OUT = pathlib.Path("phone")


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
        elif find("Psalm 46:10") is None and find("Continue"):
            break
        time.sleep(2)
    # The same thing can be said in other words: an exam is also a paper, a test, studying
    seen = []
    for _ in range(6):
        page = " ".join(n.get("text") or "" for n in nodes())
        if re.search(rf"\b({word})", page, re.I):
            return
        seen.append(page)
        if find("Continue") is None:
            break
        tap("Continue")
    shot("not-personal")
    raise SystemExit(f"FAIL: the prayer never mentions {word}. It said:\n" + "\n".join(seen))


def set_clock(hour, minute, second=0, days=0):
    now = dt.datetime.strptime(sh("date '+%Y-%m-%d %H:%M:%S'").strip(), "%Y-%m-%d %H:%M:%S")
    want = (now + dt.timedelta(days=days)).replace(hour=hour, minute=minute, second=second)
    sh("settings put global auto_time 0")
    seconds = sh(f"date -d '{want:%Y-%m-%d %H:%M:%S}' +%s").strip()
    if not seconds.isdigit():
        return print("clock: this Android cannot be told the time, so it stays as it is")
    ms = int(seconds) * 1000
    print("clock:", sh(f"cmd alarm set-time {ms}").strip(), sh("date").strip())


def wake():
    """Slow test machines: the launcher may freeze while starting, and its message would cover the app."""
    OUT.mkdir(parents=True, exist_ok=True)
    sh("settings put global hide_error_dialogs 1")
    sh("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS")
    time.sleep(20)
    sh("cmd overlay enable com.android.internal.systemui.navbar.gestural")


def allow():
    sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    sh(f"appops set {PKG} SCHEDULE_EXACT_ALARM allow")


def start():
    sh(f"am start -n {PKG}/.MainActivity")


def begin_with(request, category, word):
    """From the first page to the person's own prayer."""
    wait("Get started", secs=90)
    time.sleep(3)
    shot("1-welcome")
    tap("Get started")
    shot("2-goal")
    tap("Done")
    tap("Remind me to pray")
    wait("What are you praying for")
    tap(None, cls="EditText")
    sh(f"input text '{request.replace(' ', '%s')}'")
    sh("input keyevent BACK")
    time.sleep(1)
    tap(category)
    shot("3-request")
    tap("Begin praying")
    personal(word)
