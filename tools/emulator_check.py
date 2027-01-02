#!/usr/bin/env python3
"""Installs the app on a running emulator and does a first workout: the questions, the 3D, a logged set, a download and a restart.

It shows that the app installs, draws and remembers. The speed in an emulator says nothing about a phone.
"""
import json
import os
import re
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

APP = "app.gym.preview"
OUT = Path(sys.argv[2])


def adb(*args, binary=False):
    done = subprocess.run(["adb", *args], capture_output=True, check=True, timeout=120)
    return done.stdout if binary else done.stdout.decode(errors="replace")


def places():
    """Where every text and description on the screen is."""
    for _ in range(6):
        adb("shell", "uiautomator dump /sdcard/ui.xml || true")
        found = {}
        for node in re.findall(r"<node [^>]*>", adb("shell", "cat /sdcard/ui.xml || true")):
            box = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node)
            for text in re.findall(r' (?:text|content-desc)="([^"]+)"', node):
                a, b, c, d = map(int, box.groups())
                found.setdefault(text, ((a + c) // 2, (b + d) // 2))
        if found:
            return found
        time.sleep(3)
    fail("Could not read the screen")


def fail(why):
    picture("failed")
    (OUT / "log.txt").write_text(adb("logcat", "-d", "-t", "3000"))
    sys.exit(f"{why}\n{adb('logcat', '-d', '-b', 'crash')}")


def wait(text, seconds=60):
    """An emulator is slow, so this looks again until the text is there."""
    end = time.time() + seconds
    while text not in (seen := places()):
        if not adb("shell", f"pidof {APP} || true").strip():
            fail("The app closed itself")
        if time.time() > end:
            fail(f'"{text}" is not on the screen, only {list(seen)}')
        time.sleep(1)
    return seen[text]


def tap(text):
    adb("shell", "input", "tap", *map(str, wait(text)))
    time.sleep(1)


def picture(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))


def start():
    adb("shell", "am", "start", "-W", "-n", f"{APP}/app.gym.MainActivity")


OUT.mkdir(parents=True, exist_ok=True)
adb("install", "-r", sys.argv[1])
start()
wait("Get my plan")
time.sleep(12)
picture("1-welcome")
tap("Get my plan")
tap("Get stronger")
tap("New to it")
tap("At a gym")
tap("See the first workout")
wait("Start workout")
time.sleep(3)
picture("2-workout")
tap("Barbell Squat")
time.sleep(12)
tap("Knees cave in")
time.sleep(8)
picture("3-exercise")
adb("shell", "input", "keyevent", "BACK")
tap("Start workout")
tap("Mark as done")
wait("Rest")
picture("4-training")

# What was logged has to survive a crash.
adb("shell", "am", "force-stop", APP)
start()
tap("Continue")
wait("Done")
wait("1 of 9 sets done")
picture("5-after-restart")
adb("shell", "input", "keyevent", "BACK")

# An exercise that isn't built in
tap("Exercises")
tap("Search 680 exercises")
adb("shell", "input", "text", "zottman")
time.sleep(2)
adb("shell", "input", "keyevent", "BACK")
tap("Zottman Curl")
time.sleep(25)
picture("6-downloaded")
if "Try again" in places():
    fail("The download did not work")

# The real server answers. It knows that nobody has this address, so no email is sent.
start()
for _ in range(3):
    if "Train" not in places():
        adb("shell", "input", "keyevent", "BACK")
        time.sleep(1)
tap("Train")
tap("Settings")
tap("Sign in to back them up")
tap("Email")
adb("shell", "input", "text", "nobody@example.com")
time.sleep(1)
tap("Send me a code")
end = time.time() + 40
while not (answer := [t for t in places() if t.startswith(("That email", "The server", "Too many", "No connection", "We sent"))]):
    if time.time() > end:
        fail("The server did not answer")
    time.sleep(1)
picture("7-sign-in")
print(answer[0])
if answer[0].startswith("No connection"):
    fail("The app can't reach the server")

# Google sign-in needs a Google account, which an emulator doesn't have. So this only shows that the server allows it
# and that Google's window or an explanation comes up.
cloud = (Path(__file__).parent.parent / "shared/src/commonMain/kotlin/app/gym/data/Cloud.kt").read_text()
url, key = (re.search(f'const val {name} = "(.+?)"', cloud)[1] for name in ("URL", "KEY"))
with urllib.request.urlopen(urllib.request.Request(f"{url}/auth/v1/settings", headers={"apikey": key})) as answer:
    providers = json.load(answer)["external"]
print("Turned on:", [name for name, on in providers.items() if on is True])
if not providers["google"]:
    fail("Google is not turned on in Supabase")
tap("Continue with Google")
time.sleep(12)
picture("8-google")
print("After Google:", list(places()))
print(adb("shell", "logcat -d -v brief | grep -iE 'Google  *\\(|credential|identity.googleid' | tail -40 || true"))
if not adb("shell", f"pidof {APP} || true").strip():
    fail("The app closed itself")


def scroll_to(start_of_text):
    for _ in range(8):
        if found := [t for t in places() if t.startswith(start_of_text)]:
            return found[0]
        adb("shell", "input", "swipe", "500", "1700", "500", "900", "400")
        time.sleep(1)
    fail(f'"{start_of_text}" is not on the screen')


def logged(pattern, seconds):
    end = time.time() + seconds
    while time.time() < end:
        if found := re.findall(pattern, adb("logcat", "-d", "-v", "brief")):
            return found
        time.sleep(3)
    return []


# Reports and counts: silent until the user agrees, then they reach Firebase. The debug setting keeps these counts out of the real ones.
adb("shell", "am", "force-stop", APP)
adb("shell", "setprop", "debug.firebase.analytics.app", APP)
for tag in ("FA", "FA-SVC", "FirebaseCrashlytics"):
    adb("shell", "setprop", f"log.tag.{tag}", "VERBOSE")
adb("logcat", "-c")
start()
agree = scroll_to("Yes, that")
picture("9-reports")
SENT = r"Successful upload.*"
if logged(SENT, 20):
    fail("Something was sent before the user agreed")
tap(agree)
tap("Plans")
tap(scroll_to("Build a workout with Premium"))
wait("Not now")
if not logged(r".*saw_prices.*", 60):
    fail("The step was not counted")
print("Counts:", logged(SENT, 120) or fail("The counts did not reach Firebase"))
if os.environ.get("CRASH") == "true":
    adb("shell", "am", "crash", APP)
    time.sleep(8)
    adb("shell", "am", "force-stop", APP)
    start()
    print("Crash:", logged(r".*Crashlytics.*(?:upload|sent|enqueue).*", 60))
    time.sleep(30)
    print(adb("shell", "logcat -d -v brief | grep -E 'Crashlytics|TransportRuntime|CctTransport' | tail -60"))

# The same app with RevenueCat in it, but with a key that belongs to nobody. It has to start and to explain itself.
if len(sys.argv) > 3 and Path(sys.argv[3]).exists():
    adb("logcat", "-c")
    adb("install", "-r", sys.argv[3])
    adb("shell", "am", "force-stop", APP)
    start()
    tap("Settings")
    for _ in range(6):
        if "See what Premium adds" in places():
            break
        adb("shell", "input", "swipe", "500", "1700", "500", "700", "400")
        time.sleep(1)
    tap("See what Premium adds")
    for _ in range(3):
        adb("shell", "input", "swipe", "500", "1700", "500", "700", "400")
    wait("Try again")
    picture("10-shop")
    if not adb("shell", f"pidof {APP} || true").strip():
        fail("The app closed itself")
    print(adb("shell", "logcat -d -v brief | grep -E 'Purchases|FirebaseApp|FirebaseCrashlytics|FA  *\\(|FA-SVC' | tail -20 || true"))
print("Everything worked")
