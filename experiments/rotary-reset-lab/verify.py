"""Cross-check the DHU walk with the previously recorded X9U home coordinates."""
import csv, re
from pathlib import Path

p = Path(__file__).resolve().parent
log = (p / 'results/final.log').read_text().splitlines()
with (p / '../rotary-step-lab/x9u-zones/home.csv').open() as f:
    boxes = [tuple(map(int, row[1:])) for row in list(csv.reader(f))[1:11]]
seq = 'LLLL' + 'R'*9 + 'L'*9 + 'RR'
lines = [row for row in log if ' auto ' in row]
matches = [m for row in lines if (m := re.search(r'auto step=(\d+) target=(\d+) center=(\d+),(\d+)',row))]
assert len(matches) >= len(seq)
pos = 4
for i, key in enumerate(seq):
    pos += 1 if key == 'R' else -1
    x,y,r,b = boxes[pos]
    assert (i+1,pos,(x+r)//2,(y+b)//2) == tuple(map(int,matches[i].groups()))
    assert (p / 'results'/ f'final{i+1}.png').is_file()
assert any('mock press at=2' in row for row in lines)
assert sum('restore all; observed=1' in row for row in lines) >= len(seq)
print(f'{len(seq)} matching steps, ended at index {pos}, confirmation received')
expected = [3,2,3,2]
assert [int(m.group(2)) for m in matches[24:28]]==expected
assert len(matches)==28
print('12 fast inputs in four groups, observed four moves')
