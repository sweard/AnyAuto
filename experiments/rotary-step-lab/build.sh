#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME=${JAVA_HOME:-$HOME/Library/Java/JavaVirtualMachines/jbr-21.0.6/Contents/Home}
export ANDROID_HOME=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export PATH="$JAVA_HOME/bin:$PATH"
work=$(mktemp -d "${TMPDIR:-/tmp}/rotary-compile.XXXXXX")
project="$work/project"
mkdir "$project"
git -C ../.. archive e9e14f98f9cf327b661210f0ba1bd9f0a86c2782 build.sh tools src res | tar -x -C "$project"
echo "$work"
mkdir -p "$work"/{tools,src,res/{xml,drawable},keys}
cp AndroidManifest.xml "$work/"
cp *.java "$project"/src/com/mag/anyauto/{FocusTarget,SmartFocus}.java "$work/src/"
python3 stage.py "$work/src/SmartFocus.java"
mkdir "$work/check"
javac --release 17 -d "$work/check" "$work"/src/{FocusTarget,SmartFocus,StepOrder,StepGrid}.java tests/StepTest.java
java -cp "$work/check" com.mag.anyauto.StepTest
cp "$project"/res/drawable/{ic_launcher_*,ic_back}.xml "$work/res/drawable/"
cp -R "$project"/res/mipmap* "$work/res/"
cp "$project"/res/xml/automotive_app_desc.xml "$work/res/xml/"
cp "$project"/tools/{*.py,*.txt} "$work/tools/"
if [[ -n "${CACHE:-}" ]]; then
  cp -R "$CACHE/libs" "$work/"
  cp -R "$CACHE/tools/merger" "$work/tools/"
fi
if [[ -f .debug.keystore ]]; then cp .debug.keystore "$work/keys/anyauto.keystore"; fi
# Use the same Car App dependencies, without the phone mirror, Shizuku or release keys.
python3 - "$project/build.sh" "$work/build.sh" <<'PY'
import pathlib,sys
s=pathlib.Path(sys.argv[1]).read_text().split('# ---- 7.')[0]
s=s[:s.index('# ---- 4.')] + s[s.index('javac --release'):]
s=s.replace('35.0.0','36.0.0').replace('COMPILE_SDK=35','COMPILE_SDK=36').replace('TARGET_SDK=35','TARGET_SDK=36')
s=s.replace('APP_ID=com.mag.anyauto','APP_ID=com.zole.anyauto.steps').replace('--java build/gen ','--java build/gen --custom-package com.mag.anyauto ')
s=s.replace('. libs/deps.env', '''. libs/deps.env
LIB_JARS=$(echo $LIB_JARS | tr ' ' '\\n' | grep -v dev.rikka | tr '\\n' ' ')
LIB_MANIFESTS=$(echo $LIB_MANIFESTS | tr ' ' '\\n' | grep -v dev.rikka | tr '\\n' ' ')''')
s=s.replace('MIN_SDK=$(( LIB_MIN_SDK > 29 ? LIB_MIN_SDK : 29 ))','MIN_SDK=34')
pathlib.Path(sys.argv[2]).write_text(s)
PY
bash "$work/build.sh"
bt="$ANDROID_HOME/build-tools/36.0.0"
"$bt/apksigner" verify "$work/anyauto.apk"
"$bt/aapt2" dump badging "$work/anyauto.apk" | grep -E '^package:|^sdkVersion|^uses-permission'
unzip -l "$work/anyauto.apk" | grep car-app-api.level
if [[ ! -f .debug.keystore ]]; then install -m 600 "$work/keys/anyauto.keystore" .debug.keystore; fi
cp "$work/anyauto.apk" AnyAuto-Steps-Debug.apk
