package com.mag.anyauto;

public final class StepTest {
    public static void main(String[] args) {
        StepGrid g = new StepGrid();
        check(g,"A");
        for (char c : "BCDEFGHH".toCharArray()) {
            g.step(1,0);
            check(g,String.valueOf(c));
        }
        for (char c : "GFEDCBAA".toCharArray()) {
            g.step(-1,0);
            check(g,String.valueOf(c));
        }
        for (int row = 0; row < 8; row++) {
            for (int dy : new int[]{-1,1}) {
                StepGrid grid = new StepGrid();
                for (int n = 0; n < row; n++) grid.step(1,0);
                FocusTarget t = grid.focus.selected();
                FocusTarget expected = FocusTarget.next(grid.frame.boxes,t.x(),t.y(),0,dy);
                grid.step(0,dy);
                check(grid,grid.label(expected == null ? t : expected));
            }
        }
        g.step(1,0); g.step(1,0);
        g.step(0,1); check(g,"E");
        g.step(0,1); check(g,"H");
        g.step(0,-1); check(g,"E");
        g.step(0,-1); check(g,"C");
        g.step(1,0); check(g,"D");
        g.step(0,0); check(g,"D");
        g.step(0,1); check(g,"F");
        System.out.println("PASS horizontal order, boundaries, 16 spatial comparisons, mixed moves");
    }

    static void check(StepGrid g, String expected) {
        if (!expected.equals(g.selected())) throw new AssertionError(expected + " != " + g.selected());
    }
}
