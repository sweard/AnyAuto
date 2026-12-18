#!/bin/bash
set -eu
cd "$(dirname "$0")"
t=$(mktemp -d "${TMPDIR:-/tmp}/aa-reader.XXXXXX")
trap 'rm -rf "$t"' EXIT
bash restore.sh rotate-wake-debug "$t/app"
cat > "$t/SystemClock.java" <<'EOF'
package android.os;
public class SystemClock { public static long elapsedRealtime() {return System.nanoTime()/1000000;} }
EOF
cat > "$t/Log.java" <<'EOF'
package android.util;
public class Log {public static void i(String tag,String message){} public static void w(String tag,String message){throw new AssertionError(message);} }
EOF
cat > "$t/IdleTest.java" <<'EOF'
package com.mag.anyauto;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static android.os.SystemClock.elapsedRealtime;
interface IDisplayService { long[] rotarySnapshot(int display, long since, boolean verify) throws Exception; }
class IdleTest {
    static long[] step(long at) {return new long[]{7,-1,at,7,-1,at,7,-1,at};}
    public static void main(String[] args) throws Exception {
        for(int mode=0;mode<6;mode++){
            final int test=mode;
            var pending=new CountDownLatch(1);
            var resume=new CountDownLatch(1);
            var seen=new LinkedBlockingQueue<Integer>();
            var polls=new AtomicInteger();
            long now=elapsedRealtime();
            var reader=new KnobReader(1,(id,since,verify)->{
                int n=polls.incrementAndGet();
                if(n==1){
                    assert verify;
                    if(test==0)return null;
                    if(test==1)return new long[0];
                    if(test==2)return step(now-600);
                    if(test==3)return step(now);
                    pending.countDown();
                    resume.await();
                    return new long[]{4,13,now};
                }
                assert !verify;
                // The host appends rows to its history. Keep the prior key in the next snapshot.
                return new long[]{4,13,now,7,-1,now+10,7,-1,now+10,7,-1,now+10};
            },now,(src,rows)->rows.forEach(r->seen.add(r.delta())));
            reader.setDaemon(true);
            reader.start();
            if(test>=4){
                assert pending.await(1,TimeUnit.SECONDS);
                if(test==4)reader.wake();else reader.cancel();
                resume.countDown();
            }
            if(test==3||test==4){
                assert Integer.valueOf(-1).equals(seen.poll(1,TimeUnit.SECONDS));
                reader.cancel();
            }
            reader.join(1000);
            assert !reader.isAlive() && seen.isEmpty();
            if(test<3 || test==5)assert polls.get()==1;
        }
        System.out.println("PASS host mismatch, empty, stale, single turn, nudge race, cancel");
    }
}
EOF
src="$t/app"/src/com/mag/anyauto
javac --release 17 -d "$t/classes" "$t"/*.java "$src"/{KnobReader,RotaryRows}.java
java -ea -cp "$t/classes" com.mag.anyauto.IdleTest
