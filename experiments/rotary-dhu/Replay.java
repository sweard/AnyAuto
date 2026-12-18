package com.mag.anyauto;
import java.util.*;
import java.io.*;
class Replay {
    public static void main(String[] args) throws Exception {
        var actual = new StringBuilder();
        var filter = new RotaryRows(0);
        var in = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line=in.readLine())!=null;) {
            if (line.startsWith("#")) {
                if (!actual.toString().equals(line.substring(1))) throw new AssertionError(actual + " vs "+line);
                System.out.println("OK " + actual);
                filter = new RotaryRows(0);
                actual.setLength(0);
                continue;
            }
            String[] parts=line.split(" ");
            var rows = new ArrayList<RotaryRows.Sample>();
            for(int i=1;i<parts.length;i+=3) {
                var r=RotaryRows.parse("    12-18 17:20:00.000 D CarApp.H : Received interaction event: RotaryScroll(event=RotaryScrollEvent(verticalScrollPixels="+parts[i+1]+".0,horizontalScrollPixels=64.0,uptimeMillis="+parts[i]+",deviceId=0), timeMillis="+parts[i+2]+").");
                if (r==null) throw new AssertionError();
                rows.add(r);
            }
            long now=Long.parseLong(parts[0]);
            for(var r:filter.accept(rows,now)) actual.append(r.delta()>0?"R":"L");
            if(!filter.accept(rows,now).isEmpty()) throw new AssertionError("duplicate");
        }
        var r=new RotaryRows.Sample(10,1,10);
        var f=new RotaryRows(1);
        if(!f.accept(List.of(r,r),13).isEmpty() || f.accept(List.of(r,r,r),15).size()!=1) throw new AssertionError();
        if(!new RotaryRows(12).accept(List.of(r,r,r),15).isEmpty() || !new RotaryRows(0).accept(List.of(r,r,r),600).isEmpty()) throw new AssertionError();
        System.out.println("OK split, stale, session boundary");
    }
}
