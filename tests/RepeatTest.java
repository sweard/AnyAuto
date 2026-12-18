package com.mag.anyauto;

import java.util.List;

import com.mag.anyauto.SmartFocus.Frame;

public class RepeatTest {
    public static void main(String[] args) {
        FocusTarget plus = new FocusTarget(734, 10, 790, 66);
        FocusTarget minus = new FocusTarget(734, 66, 790, 122);
        FocusTarget row = new FocusTarget(22, 230, 278, 284);
        FocusTarget traffic = new FocusTarget(131, 334, 191, 390);
        List<FocusTarget> boxes = List.of(plus, minus, row, traffic);

        // Landing on the bottom of either pane must not swallow the next press.
        assert !PanExit.leave(boxes, plus, minus, RailLayout.BOTTOM, RailLayout.BOTTOM);
        assert !PanExit.leave(boxes, row, traffic, RailLayout.BOTTOM, RailLayout.BOTTOM);
        assert PanExit.leave(boxes, minus, minus, RailLayout.BOTTOM, RailLayout.BOTTOM);
        assert PanExit.leave(boxes, traffic, traffic, RailLayout.BOTTOM, RailLayout.BOTTOM);
        assert !PanExit.leave(boxes, plus, plus, RailLayout.BOTTOM, RailLayout.BOTTOM);
        assert !PanExit.leave(boxes, null, minus, RailLayout.BOTTOM, RailLayout.BOTTOM);
        assert !PanExit.leave(boxes, minus, null, RailLayout.BOTTOM, RailLayout.BOTTOM);

        SmartFocus focus = new SmartFocus(true);
        Frame page = new Frame(1, boxes, false, null, 300);
        assert focus.update(page, 800, 400, 762, 38, 0, 0) == plus;
        RepeatWindow repeat = new RepeatWindow(focus, page, 100);
        assert repeat.valid(page, 2099);
        repeat.renew(focus, page, 2100);
        assert repeat.valid(page, 4100);
        assert !repeat.valid(new Frame(2, boxes, false, null, 300), 4200);
        assert !repeat.valid(new Frame(1, List.of(plus, minus), false, null, 300), 4200);
        assert !repeat.valid(new Frame(1, boxes, true, null, 300), 4200);
        assert !repeat.valid(new Frame(1, boxes, false, null), 4200);
        assert !repeat.valid(new Frame(SmartFocus.Status.MISSING), 4200);
        assert focus.update(page, 800, 400, 762, 38, 0, 1) == minus;
        assert !repeat.valid(page, 4300);
        repeat.renew(focus, page, 4300);
        assert repeat.valid(page, 7299) && !repeat.valid(page, 7300);
        assert repeat.remaining(7301) == 0;

        // A host focus change must survive deduplication of an earlier nudge.
        String key = "CarApp.H : Received interaction event: Key(event=KeyEvent(nativeKeyEvent=KeyEvent { "
                + "action=ACTION_DOWN, keyCode=KEYCODE_SYSTEM_NAVIGATION_UP, repeatCount=0, "
                + "eventTime=125213521000000, deviceId=0, displayId=-1 }), timeMillis=125213526).";
        var sample = RotaryRows.parse(key);
        assert sample != null && sample.delta() == RotaryRows.NUDGE;
        assert RotaryRows.parse(key.replace("ACTION_DOWN", "ACTION_UP")) == null;
        assert RotaryRows.parse(key.replace("SYSTEM_NAVIGATION_UP", "DPAD_CENTER")) == null;
        var parser = new RotaryRows(125213500);
        assert parser.accept(List.of(sample, sample), 125213527).size() == 1;
        assert parser.accept(List.of(sample), 125213530).isEmpty();
        var lost = List.of(new RotaryRows.Sample(0, RotaryRows.FOCUS_LOST, 125213532));
        assert parser.accept(lost, 125213533).equals(lost);
        System.out.println("Repeat tests passed");
    }
}
