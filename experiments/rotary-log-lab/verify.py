"""Offline check for this X9U/DHU recording. No Android connection required."""
import json
from pathlib import Path
from statistics import median

trials = json.loads((Path(__file__).resolve().parent.parent / "rotary-dhu" / "samples.json").read_text())
# The inactive window and the three turns to focus PAN are outside the score.
expected = dict(list="", list2="LRRLLLLRRR",
                map="RLRLRRRLLL", pan2="RLLRRRRLLL",
                fast="RLRLLR RRRRR LLLLL R L", proof="RRLLRL LRLLRR LRRRLL RL")
total = 0
for name, test in trials.items():
    prev, events = [], []
    assert test["polls"] == test["unchanged"] + len(test["samples"])
    for end, rows in test["samples"]:
        # Compare with the previous snapshot, retaining order and multiplicity.
        now = [r[:3] for r in rows]
        n = min(len(prev), len(now))
        while n and prev[-n:] != now[:n]:
            n -= 1
        assert not (prev and now and not n), "ambiguous rollover"
        events.extend([(*r, end) for r in rows[n:]])
        prev = now
    if name == "pan2":
        assert [r[1] for r in events[:9]] == [64]*9
        events = events[9:]
    assert len(events) % 3 == 0
    seq, latency, read = "", [], []
    for start in range(0, len(events), 3):
        triplet = events[start:start+3]
        stamp, delta = triplet[0][:2]
        assert all(r[:2] == (stamp, delta) for r in triplet)
        assert abs(delta) == 64
        seq += "R" if delta > 0 else "L"
        latency.append(triplet[-1][-1]-stamp)
        if name == "proof":
            read.append(triplet[-1][3]-stamp)
    assert seq == expected[name].replace(" ", ""), (name, seq)
    total += len(seq)
    def stats(values):
        return (min(values), median(values), max(values)) if values else "-"
    print(name, len(events), seq, "dump_ms", stats(latency), "read_ms", stats(read))
    if read:
        print("read delays",read)
assert total == 68
print("Verified",total,"rotations in focused windows")
