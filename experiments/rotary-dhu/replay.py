from pathlib import Path
import json
trials = json.loads(Path(__file__).with_name("samples.json").read_text())
expected = dict(list="", list2="LRRLLLLRRR", map="RLRLRRRLLL",pan2="RRRRLLRRRRLLL",fast="RLRLLRRRRRRLLLLLRL",proof="RRLLRLLRLLRRLRRRLLRL")
for name,case in trials.items():
    for end,rows in case["samples"]:
        print(end,*(i for row in rows for i in [row[0], row[1], row[2] if len(row)>2 else row[0]]))
    print("#"+expected[name])
