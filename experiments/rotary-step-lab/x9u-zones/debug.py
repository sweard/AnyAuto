from pathlib import Path
def replace(p,a,b):
    s=Path(p).read_text()
    assert a in s,a
    Path(p).write_text(s.replace(a,b))
for a,b in [('BT=$SDK/build-tools/35.0.0','BT=$SDK/build-tools/36.0.0'),('COMPILE_SDK=35','COMPILE_SDK=36'),('APP_ID=com.mag.anyauto','APP_ID=com.zole.anyauto.debug'),('TARGET_SDK=35','TARGET_SDK=36'),('--java build/gen --extra-packages','--java build/gen --custom-package com.mag.anyauto --extra-packages')]:
    replace('build.sh',a,b)
replace('AndroidManifest.xml','<application\n','<application android:debuggable="true"\n')
replace('AndroidManifest.xml','android:authorities="com.mag.anyauto.', 'android:authorities="com.zole.anyauto.debug.')
replace('res/values/strings.xml','>AnyAuto</string>', '>AnyAuto Debug</string>')
for p in Path('res').glob('values*/strings.xml'):
    replace(p, '>AnyAuto · ', '>AnyAuto Debug · ')
