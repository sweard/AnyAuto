package com.mag.anyauto;
import java.util.Arrays;

// Synthetic binary masks only. No vehicle, location or application data.
class PanIconRegression {
    static final int W = 670, H = 400;
    static void draw(int[] a, int x, int y, int size, boolean light, boolean arrows, boolean ring) {
        int ink = light ? 0xffffffff : 0xff101010;
        int bg = light ? 0xff1a1a1a : 0xffeeeeee;
        for (int i = 0; i < a.length; i++) {
            double dx = Math.abs(i%W + .5-x)*26/size, dy = Math.abs(i/W + .5-y)*26/size;
            double r = Math.hypot(dx,dy);
            if (r > 32) continue;
            double u = Math.max(dx,dy), v = Math.min(dx,dy);
            boolean stem = u < 13 && v < 1.35;
            boolean head = arrows && v < 6 && Math.abs(u+v-11.5)<1.45;
            a[i] = (r >= 25 && r < 28 && ring || stem || head) ? ink : bg;
        }
    }
    public static void main(String[] args) {
        int[] a = new int[W*H];
        for (boolean light : new boolean[]{true,false}) {
            for (int size : new int[]{26,36,52}) {
                Arrays.fill(a,0xff838383);
                draw(a,100,90,size,light,true,true);
                PanIcon.Hit hit = PanIcon.find(a,W,H);
                assert hit != null && hit.x()==100 && hit.y()==90 : size;
                draw(a,530,280,size,light,true,true);
                assert PanIcon.find(a,W,H)==null;
                draw(a,100,90,size,light,false,true);
                draw(a,530,280,size,light,true,false);
                assert PanIcon.find(a,W,H)==null;
            }
        }
        assert PanIcon.find(a,0,0)==null;
        System.out.println("Pan icon tests passed");
    }
}
