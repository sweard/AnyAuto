package com.mag.anyauto;
import android.os.SystemClock;
import java.util.ArrayList;
interface IDisplayService { long[] rotarySnapshot(int display, long since, boolean verify) throws android.os.RemoteException; }
public class TimerTest {
 public static void main(String[] args) throws Exception {
    var times=new ArrayList<Long>();
    var reader=new KnobReader(1,(id,start,verify)->{
        times.add(System.nanoTime()/1000000);
        SystemClock.time=switch(times.size()) { case 1 -> 100; case 2 -> 900; case 3 -> 2600; default -> 20100; };
        return new long[0];
    },0,(r,steps)->{throw new AssertionError();});
    reader.setDaemon(true);
    reader.start();
    reader.join(2000);
    assert times.size()==4 && !reader.isAlive() : times.size();
    int[] minimum={65,135,265};
    for(int i=0;i<3;i++){
      long dt=times.get(i+1)-times.get(i);
      System.out.println("wait="+dt+"ms");
      assert dt>=minimum[i]-2 && dt<minimum[i]+100;
    }
    System.out.println("PASS adaptive waits and 20s cutoff (simulated clock)");
 }
}
