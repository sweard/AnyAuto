"""Stage the experiment only in the temporary build tree."""
from pathlib import Path
import sys, tempfile
p = Path(sys.argv[1]).resolve()
if not (p.name == "SmartFocus.java" and p.parent.name == "src" and
        p.parents[1].name.startswith("rotary-compile.") and
        p.parents[2] == Path(tempfile.gettempdir()).resolve() and not p.samefile("../../src/com/mag/anyauto/SmartFocus.java")):
    raise SystemExit("Expected an isolated SDK build")
s = p.read_text()
original = "FocusTarget next = FocusTarget.next(frame.boxes, current.x(), current.y(), dx, dy);"
if s.count(original) != 1:
    raise SystemExit("Check the current SmartFocus update method")
p.write_text(s.replace(original, """FocusTarget next = dx == 0
                    ? FocusTarget.next(frame.boxes, current.x(), current.y(), dx, dy)
                    : StepOrder.adjacent(frame.boxes, current, dx);"""))
