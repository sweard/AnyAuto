package com.mag.anyauto;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** Offline emulator experiment. A known position alone never authorizes input. */
final class PanMemoTest {
    record Memo(int display, int width, int height, PanIcon.Hit hit, int[] glyph) {}
    static Memo remember(int display, BufferedImage image) {
        int w=image.getWidth(), h=image.getHeight();
        var hit=PanIcon.find(image.getRGB(0,0,w,h,null,0,w),w,h);
        if (hit==null) return null;
        int r=hit.size()*3/5;
        int[] glyph=image.getRGB(hit.x()-r,hit.y()-r,2*r,2*r,null,0,2*r);
        return new Memo(display,w,h,hit,glyph);
    }
    static boolean visible(Memo memo, int display, BufferedImage current) {
        if (memo==null || memo.display()!=display || memo.width()!=current.getWidth()
                || memo.height()!=current.getHeight()) return false;
        PanIcon.Hit hit=memo.hit();
        int r=hit.size()*3/5;
        int[] now=current.getRGB(hit.x()-r,hit.y()-r,2*r,2*r,null,0,2*r);
        int errors=0;
        for (int i=0;i<now.length;i++) {
            int ref=memo.glyph()[i], observed=now[i];
            if (Math.abs((ref&255)-(observed&255))>32
                    || Math.abs(((ref>>8)&255)-((observed>>8)&255))>32
                    || Math.abs(((ref>>16)&255)-((observed>>16)&255))>32) errors++;
        }
        return errors*100 <= 2*now.length;
    }
    static BufferedImage read(String name) throws Exception {
        return ImageIO.read(new File("hit-results/"+name+".png"));
    }
    public static void main(String[] args) throws Exception {
        Memo memo=remember(63,read("densebefore"));
        if (memo==null) throw new AssertionError("missing focused button");
        System.out.println(memo.hit());
        for (String name : new String[]{"densebefore","denseafter","densehit","densehitout","densevisible"}) {
            boolean result=visible(memo,63,read(name));
            System.out.println(name+" "+result);
            if (result==name.equals("densehit")) throw new AssertionError(name);
        }
        if (visible(memo,64,read("densevisible")) || visible(memo,63,read("widein"))
                || remember(63,read("densehit"))!=null) throw new AssertionError("stale cache");
    }
}
