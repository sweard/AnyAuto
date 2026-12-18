package com.mag.anyauto;
import javax.imageio.ImageIO;
import java.io.File;

class PanIconTest {
    public static void main(String[] args) throws Exception {
        for (String f : args) {
            var b = ImageIO.read(new File(f));
            int w = b.getWidth(), h = b.getHeight();
            int[] p = b.getRGB(0,0,w,h,null,0,w);
            long start = System.nanoTime();
            var t = PanIcon.find(p,w,h);
            System.out.println(f + " " + t + " " + (System.nanoTime()-start)/1000000 + "ms");
        }
    }
}
