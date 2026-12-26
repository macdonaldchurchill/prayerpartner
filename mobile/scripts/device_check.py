#!/usr/bin/env python3
"""Uses the installed APK the way a person would, then proves the reminders ring with the app closed.
Run with one emulator or test phone connected: device_check.py path/to.apk out-folder [old.apk same-key.apk]
With an old version (2.0) and a build signed with the same key, it first proves that an update keeps everything."""
import re, sys, time
import phone
from phone import *

APK = sys.argv[1]
phone.OUT = OUT = pathlib.Path(sys.argv[2])
wake()

if len(sys.argv) > 4:
    old, new = sys.argv[3:5]
    adb("install", "-r", old)
    allow()
    set_clock(10, 0)
    start()
    begin_with("Rent for January", "Provision and Work", "Rent")
    tap("Back")
    tap("Home")
    wait("Rent for January")
    shot("0-old-version")
    adb("install", "-r", new)
    sh("svc wifi disable; svc data disable")
    start()
    wait("Rent for January", secs=60)
    time.sleep(4)
    shot("0-after-update")
    ok("the update keeps the prayer request", True)
    tap("Begin morning prayer")
    personal("Rent", secs=15)
    ok("the update keeps the prayers already on the phone, with no internet", True)
    sh(f"am force-stop {PKG}")
    start()
    wait("Rent for January", secs=60)
    time.sleep(3)
    left = sh(f"run-as {PKG} ls -a . files")
    ok("the old copy is cleared once the new one is saved", "app_webview" not in left and "prayers.json" in left)
    sh("svc wifi enable; svc data enable")
    adb("uninstall", PKG)
    time.sleep(5)

adb("install", "-r", APK)
info = sh(f"dumpsys package {PKG}")
ok("asks for internet, and nothing else that is new", "android.permission.INTERNET" in info and "ACCESS_FINE_LOCATION" not in info)
allow()
set_clock(10, 0)
start()
EXAM = "exam|test|paper|stud(y|ie)|question"
begin_with("My exam on Monday", "Guidance and Decisions", EXAM)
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
personal(EXAM, secs=15)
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
personal(EXAM)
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
    sh(f"am force-stop {PKG}")
    start()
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
