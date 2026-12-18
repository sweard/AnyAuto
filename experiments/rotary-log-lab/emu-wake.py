"""Emulator-only harness. Start a bounded reader for a new PAN or a fresh nudge after cutoff."""
import re,subprocess,sys
serial=sys.argv[1]
if not re.fullmatch(r'emulator-\d+',serial):
    raise SystemExit('Requires a test AVD')
adb=['adb','-s',serial]
pkg='com.zole.anyauto.debug'
pid=subprocess.check_output(adb+['shell','pidof',pkg],text=True).strip()
if not pid.isdecimal(): raise SystemExit('Open the test page first')
apk=subprocess.check_output(adb+['shell','pm','path',pkg],text=True).strip().removeprefix('package:')
if not re.fullmatch('/data/app/[a-zA-Z0-9=~+./_-]+/base.apk',apk): raise SystemExit('Unexpected APK location')
reader=None
started=0
tail=subprocess.Popen(adb+['logcat','-T','1','-v','threadtime','-s','StepLab:I','AA.Turn:I'],stdout=subprocess.PIPE,text=True)
try:
    for line in tail.stdout:
        row=line.split(None,5)
        if len(row)<6: continue
        if 'idle cutoff' in line and started:
            print('cutoff',flush=True)
            reader=None
        if row[2]!=pid or 'StepLab' not in line: continue
        print(line.strip(),flush=True)
        if 'destroyed' in line or 'mode pan=false' in line: break
        if reader is None and ('ready pan=true' in line or re.search('step=\\d+ (NEXT|PREV|UP|DOWN) ',line)):
            started+=1
            print('session',started,flush=True)
            reader=subprocess.Popen(adb+['shell','CLASSPATH='+apk,'app_process','/system/bin','com.mag.anyauto.LabLink','adaptive','26'])
        if started>=2 and 'rotate -1' in line: break
finally:
    tail.terminate()
    tail.wait()
