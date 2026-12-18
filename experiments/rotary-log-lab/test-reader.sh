#!/usr/bin/env bash
# Test the integrated reader with separate real-time and simulated clocks.
set -euo pipefail
cd "$(dirname "$0")"
src=../../src/com/mag/anyauto
work=$(mktemp -d "${TMPDIR:-/tmp}/anyauto-reader.XXXXXX")
trap 'rm -rf "$work"' EXIT
for test in reader/IdleTest timer/TimerTest; do
    suite=${test%/*}
    javac --release 17 -d "$work/$suite" "$src"/{KnobReader,RotaryRows}.java "$suite"/*.java
    java -ea -cp "$work/$suite" "com.mag.anyauto.${test#*/}"
done
