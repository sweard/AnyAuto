package com.mag.anyauto;
import java.util.List;

public final class PanExitTest {
    public static void main(String[] args) {
        FocusTarget a = new FocusTarget(20, 12, 280, 70, true);
        FocusTarget b = new FocusTarget(20, 76, 146, 180);
        FocusTarget c = new FocusTarget(154, 76, 280, 180);
        FocusTarget d = new FocusTarget(20, 330, 280, 396);
        List<FocusTarget> boxes = List.of(a,b,c,d);
        assert !PanExit.atBottom(boxes, null);
        assert !PanExit.atBottom(boxes, a);
        assert !PanExit.atBottom(boxes, b);
        assert !PanExit.atBottom(boxes, c);
        assert PanExit.atBottom(boxes, d);
        assert !PanExit.atBottom(List.of(d), d);
        assert !PanExit.atBottom(List.of(a,b,c), d);
        assert !PanExit.atBottom(boxes, new FocusTarget(20, 330, 280, 396, true));
        System.out.println("8 checks passed");
    }
}
