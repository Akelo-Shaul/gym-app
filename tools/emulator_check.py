#!/usr/bin/env python3
"""Installs the app on a running emulator, opens some exercises, and runs the speed test once.

It shows that the app installs, draws and finishes. The speed in an emulator says nothing about a phone.
"""
import re
import subprocess
import sys
import time
from pathlib import Path

APP = "app.gym.test3d"
OUT = Path(sys.argv[2])


def adb(*args, binary=False):
    done = subprocess.run(["adb", *args], capture_output=True, check=True, timeout=120)
    return done.stdout if binary else done.stdout.decode(errors="replace")


def texts():
    for _ in range(5):
        adb("shell", "uiautomator dump /sdcard/ui.xml || true")
        xml = adb("shell", "cat /sdcard/ui.xml || true")
        found = re.findall(r'<node [^>]*?text="([^"]+)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
        if found:
            return {t: ((int(a) + int(c)) // 2, (int(b) + int(d)) // 2) for t, a, b, c, d in found}
        time.sleep(3)
    sys.exit("Could not read the screen")


def tap(text):
    places = texts()
    if text not in places:
        sys.exit(f'"{text}" is not on the screen, only {list(places)}')
    adb("shell", "input", "tap", *map(str, places[text]))


def picture(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))


def alive():
    if not adb("shell", f"pidof {APP} || true").strip():
        sys.exit("The app closed itself:\n" + adb("logcat", "-d", "-b", "crash"))


OUT.mkdir(parents=True, exist_ok=True)
adb("install", "-r", sys.argv[1])
adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
time.sleep(5)
picture("home")
for name in ("Bodyweight Squat", "Barbell Bench Press", "Lat Pulldown"):
    tap(name)
    time.sleep(12)
    picture(name.lower().replace(" ", "-"))
    alive()
    adb("shell", "input", "keyevent", "BACK")
    time.sleep(2)
tap("Run speed test")
time.sleep(30)
picture("speed-test")
for _ in range(40):
    time.sleep(10)
    alive()
    if "Share result" in (seen := texts()):
        picture("results")
        print("\n".join(seen))
        break
    if any(t.startswith("The speed test") and "plays all" not in t for t in seen):
        picture("failed")
        sys.exit("\n".join(seen))
else:
    picture("failed")
    sys.exit("The speed test did not finish")
