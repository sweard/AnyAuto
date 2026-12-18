"""X9U + visible DHU lab, outside the app. Only explicit console batches can request focus."""
from pathlib import Path
import argparse
import re
import subprocess
import sys
import time

AA = "com.google.android.projection.gearhead"
DEBUG = "com.zole.anyauto.debug/com.mag.anyauto.car.AnyAutoService"
KEYS = dict(l="rotate left", r="rotate right", L="left", R="right", u="up", d="down")

# Only return focus-related lines, never store a full service dump.
CHECK = rf"""
dumpsys -t 2 telephony.registry | grep -E '^[[:space:]]*mCallState='
dumpsys -t 2 input_method | grep 'mInputShown='
dumpsys -t 2 activity service {AA}/.service.GearheadService | grep -E 'activeProjectionApps:|^ +Window [A-Za-z]|^ +hasFocus =|focused, hasWindowFocus|voice_plate .*shown|isSecureAndNotReadable: true'
dumpsys -t 2 activity service {AA}/.apphost.TemplateNavigationService | grep -E 'activity state:|isShowing:|attachedToWindow:|hasInputFocus:|windowHasFocus:|template_view \(TemplateView\)|focused, hasWindowFocus'
"""

def state(text):
    lines = [s.strip() for s in text.splitlines()]
    def values(prefix):
        return [s[len(prefix):].strip() for s in lines if s.startswith(prefix)]
    if set(values("mCallState=")) != {"0"} or set(values("mInputShown=")) != {"false"}:
        return "busy"
    apps = values("activeProjectionApps:")
    if len(apps) != 1 or not re.search(
            r"CarRegionId\{regionId=0 carDisplayId=CarDisplayId\{displayId=0\}\}"
            r"=ProjectionApp\(appKey=AppKey\(componentName=ComponentInfo\{" + re.escape(DEBUG) + r"\}", apps[0]):
        return "other app"
    if (set(values("Window ")) != {"GhFacetBar"} or set(values("hasFocus =")) != {"false"}
            or "isSecureAndNotReadable: true" in text or "voice_plate " in text):
        return "rail or overlay"
    if (values("activity state:") != ["RESUMED"] or values("isShowing:") != ["true"]
            or values("attachedToWindow:") != ["true"] or "template_view (TemplateView) [shown" not in text):
        return "no template"
    pair = values("hasInputFocus:"), values("windowHasFocus:")
    if pair == (["false"], ["false"]) and "focused, hasWindowFocus" not in text:
        return "lost"
    if pair == (["true"], ["true"]) and re.search(
            r"template_view \(TemplateView\) \[shown, [^\]]*hasFocus, hasWindowFocus\]", text):
        return "ready"
    return "uncertain"

def read_state(adb):
    return state(subprocess.check_output(adb + ["shell", CHECK], text=True, timeout=4))

def ensure_focus(probe, send):
    current = probe()
    if current == "lost":
        send("focus video on")
        # One request at most. A failed check never sends or queues the turn.
        for delay in (0.06, 0.12, 0.2):
            time.sleep(delay)
            current = probe()
            if current != "lost":
                break
        print("focus: lost ->", current, flush=True)
    else:
        print("focus:", current, flush=True)
    return current == "ready"

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--serial", required=True)
    ap.add_argument("--port", type=int, default=5299)
    ap.add_argument("--output", type=Path, required=True)
    ap.add_argument("--dhu", type=Path, default=Path.home() / "Library/Android/sdk/extras/google/auto/desktop-head-unit")
    args = ap.parse_args()
    out = args.output.resolve(strict=True)
    adb = ["adb", "-s", args.serial]
    forward = f"{args.serial} tcp:{args.port} tcp:5277"
    if forward not in subprocess.check_output(adb+["forward","--list"], text=True).splitlines():
        sys.exit("Expected X9U DHU forward is missing")
    proc = subprocess.Popen([args.dhu, "-c", Path(__file__).with_suffix(".ini"), "-i", "rotary",
                             "-a", f"127.0.0.1:{args.port}"], stdin=subprocess.PIPE, text=True)
    def send(action):
        proc.stdin.write(action + "\n")
        proc.stdin.flush()
    try:
        for line in sys.stdin:
            if proc.poll() is not None or line.strip() == "quit":
                break
            # "toolbar" explicitly navigates the native launcher before pan mode.
            # No click, back, text input or arbitrary DHU commands.
            words = line.split()
            native = words[:1] == ["toolbar"]
            if native:
                words = words[1:]
            try:
                if words == ["state"]:
                    print(read_state(adb))
                    continue
                if any(w not in KEYS and not re.fullmatch(r"ms\d{2,3}|\d{1,5}|@[a-z0-9_-]+", w) for w in words):
                    print("unknown command")
                    continue
                checked = False
                delay = .39
                for word in words:
                    if word in KEYS:
                        if not checked and not native:
                            if not ensure_focus(lambda: read_state(adb), send):
                                print("blocked, no replay")
                                break
                            checked = True
                        send("dpad " + KEYS[word])
                        time.sleep(delay)
                    elif word.startswith("ms"):
                        delay = int(word[2:])/1000
                    elif word.startswith("@"):
                        send("screenshot " + str(out/(word[1:]+".png")))
                        time.sleep(.18)
                    else:
                        time.sleep(int(word)/1000)
                        checked = False
            except (subprocess.SubprocessError, OSError) as error:
                print("stopped", type(error).__name__)
            finally:
                print("done", flush=True)
    finally:
        if proc.poll() is None:
            send("quit")
        proc.wait()

if __name__ == "__main__":
    main()
