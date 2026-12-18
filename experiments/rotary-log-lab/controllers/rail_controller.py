import time, sys, subprocess, os, pathlib, re
folder=pathlib.Path(__file__).parent
dhu=pathlib.Path.home()/'Library/Android/sdk/extras/google/auto/desktop-head-unit'
keys=dict(l='rotate left',r='rotate right',L='left',R='right',u='up',d='down',c='click',b='back')
p=subprocess.Popen([dhu,'-c',sys.argv[1]+'.ini','-i','rotary','-a','127.0.0.1:5298'],stdin=subprocess.PIPE,text=True)
def send(s):
    p.stdin.write(s+'\n')
    p.stdin.flush()
for s in sys.stdin:
    if p.poll()!=None: break
    if s.strip()=='quit':
        send('quit')
        break
    for word in s.strip().split():
        if word in keys: send('dpad '+keys[word]);time.sleep(.39)
        elif re.fullmatch('[0-9]+',word): time.sleep(int(word)/1000)
        elif re.fullmatch('@[a-z0-9_-]+',word): send('screenshot '+str(folder/(word[1:]+'.png')));time.sleep(.18)
    print('done',flush=True)
p.wait()
