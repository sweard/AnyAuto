package com.mag.anyauto;

import java.util.List;

import static com.mag.anyauto.RailLayout.*;

public class RotaryTest {
    private static int parse(String bounds) {
        return RailLayout.parse("regionInfoMap: {DEMAND_RAIL=RegionInfo{bounds=Rect(0, 0 - 80, 720)}, "
                + "RAIL=RegionInfo{bounds=Rect(" + bounds + ")}, "
                + "FULLSCREEN=RegionInfo{bounds=Rect(0, 0 - 1280, 720)}}");
    }

    private static RotaryRows.Sample rotation(int pixels) {
        return RotaryRows.parse("CarApp.H : Received interaction event: RotaryScroll(event="
                + "RotaryScrollEvent(verticalScrollPixels=" + pixels + ".0,horizontalScrollPixels=0.0,"
                + "uptimeMillis=100,deviceId=0), timeMillis=105)");
    }

    public static void main(String[] args) {
        assert parse("0, 0 - 110, 720") == LEFT;
        assert parse("1170, 0 - 1280, 720") == RIGHT;
        assert parse("0, 0 - 1280, 80") == TOP;
        assert parse("0, 640 - 1280, 720") == BOTTOM;
        assert parse("0, 0 - 110, 650") == UNKNOWN;
        assert parse("200, 0 - 310, 720") == UNKNOWN;
        assert parse("0, 0 - 1280, 720") == UNKNOWN;
        assert parse("0, 0 - 80, 720)}, RAIL=RegionInfo{bounds=Rect(1200, 0 - 1280, 720") == UNKNOWN;

        FocusTarget first = new FocusTarget(10, 10, 110, 70);
        FocusTarget last = new FocusTarget(10, 100, 110, 160);
        List<FocusTarget> boxes = List.of(first, last);
        for (int rail : new int[]{LEFT, RIGHT}) {
            int dx = rail == LEFT ? -1 : 1;
            FocusTarget edge = rail == LEFT ? first : last;
            FocusTarget next = StepOrder.adjacent(boxes, edge, dx, 0);
            assert PanExit.leave(boxes, edge, next, rail, rail);
            assert !PanExit.leave(boxes, edge, next, BOTTOM, rail);
            assert !PanExit.leave(boxes, edge, StepOrder.adjacent(boxes, edge, -dx, 0), rail, rail);
            assert !PanExit.leave(List.of(edge), edge, edge, rail, rail);
        }
        assert PanExit.leave(boxes, first, first, TOP, TOP);
        assert !PanExit.leave(boxes, last, last, TOP, TOP);

        NudgePairs pairs = new NudgePairs();
        assert pairs.take(RIGHT, 1000, true);
        assert !pairs.take(RIGHT, 984, false);
        assert pairs.take(LEFT, 1100, false);
        assert !pairs.take(LEFT, 1210, true);
        assert pairs.take(RIGHT, 1300, false);
        assert pairs.take(RIGHT, 1350, false);
        assert !pairs.take(RIGHT, 1320, true);
        assert !pairs.take(RIGHT, 1370, true);
        assert pairs.take(LEFT, 1400, false);
        assert pairs.take(LEFT, 1900, true);

        assert rotation(0) == null && rotation(128) == null;
        for (int pixels : new int[]{64, -64, 88, -88}) {
            var step = rotation(pixels);
            assert step.delta() == Integer.signum(pixels);
            var rows = List.of(step, step, step);
            RotaryRows filter = new RotaryRows(100);
            assert filter.accept(rows.subList(0, 2), 120).isEmpty();
            assert filter.accept(rows, 150).equals(List.of(step));
            assert filter.accept(rows, 160).isEmpty();
            assert new RotaryRows(106).accept(rows, 160).isEmpty();
            assert new RotaryRows(0).accept(rows, 606).isEmpty();
        }
        System.out.println("Rotary tests passed");
    }
}
