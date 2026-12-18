set -eu
javac --release 17 -d check src/com/mag/anyauto/{StepOrder,FocusTarget,FocusCandidates,SmartFocus,UcarTargets}.java check/*.java
for t in StepTest FocusCandidatesTest ZoneTest; do java -ea -cp check com.mag.anyauto.$t; done
