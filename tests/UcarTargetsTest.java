package com.mag.anyauto;

import java.util.ArrayList;
import java.util.List;

import com.mag.anyauto.SmartFocus.Frame;

/** Amap car screens at 800x400. Input order follows the scan, not visual order. */
public class UcarTargetsTest {
    private static FocusTarget box(int l, int t, int r, int b) {
        return new FocusTarget(l, t, r, b);
    }

    private static Frame scan(UcarTargets u, FocusTarget... input) {
        List<FocusTarget> boxes = new ArrayList<>(List.of(input));
        int split = u.normalize(boxes, 800);
        return new Frame(7, boxes, false, null, split);
    }

    private static void order(Frame frame, FocusTarget... expected) {
        assert frame.boxes.size() == expected.length;
        for (int i = 0; i < expected.length; i++) {
            FocusTarget t = expected[i];
            assert frame.boxes.contains(t);
            for (int dx : new int[]{-1, 1}) {
                int next = Math.max(0, Math.min(expected.length - 1, i + dx));
                assert StepOrder.adjacent(frame.boxes, t, dx, frame.splitX) == expected[next];
            }
        }
    }

    private static void home() {
        UcarTargets u = new UcarTargets();
        FocusTarget search = box(10, 10, 290, 72), home = box(22, 92, 146, 170);
        FocusTarget company = box(154, 92, 278, 170), history = box(22, 176, 278, 230);
        FocusTarget cruise = box(10, 334, 70, 390), zoom = box(734, 10, 790, 66);
        FocusTarget filler = box(10, 290, 60, 334), icon = box(70, 334, 130, 390);
        u.record("hc_home_search", search, true, false, false);
        u.record("hc_go_home", home, true, false, false);
        u.record("hc_go_company", company, true, false, false);
        u.record("hc_cruise", cruise, true, false, false);
        u.record("hc_common_scale_large_btn", zoom, true, false, false);
        u.record("", filler, true, true, false);
        u.record("", icon, true, true, false);
        Frame frame = scan(u, zoom, history, cruise, filler, icon, search,
                box(192, 102, 278, 136), box(60, 102, 146, 136));
        order(frame, search, home, company, history, cruise, icon, zoom);
        SmartFocus focus = new SmartFocus(true);
        assert focus.update(frame, 800, 400, 400, 200, 0, 0) == search;
        assert focus.update(frame, 800, 400, 150, 41, 1, 0) == home;
        assert focus.update(frame, 800, 400, 84, 131, 1, 0) == company;
        assert focus.update(frame, 800, 400, 216, 131, 0, -1) == search;
        assert focus.update(frame, 800, 400, 150, 41, 0, 1) == home;
        FocusTarget a = box(22, 92, 80, 170), b = box(80, 92, 146, 170);
        order(scan(u, a, b), a, b);
        Frame unknown = scan(new UcarTargets(), search, zoom, home, filler);
        assert unknown.splitX == StepOrder.SPATIAL && unknown.boxes.contains(filler);
        assert new SmartFocus(true).update(unknown, 800, 400, 150, 41, 1, 0) == zoom;
    }

    private static void search() {
        UcarTargets u = new UcarTargets();
        FocusTarget back = box(14, 22, 54, 62), input = new FocusTarget(104, 10, 437, 74, true);
        FocusTarget first = box(26, 80, 437, 158), last = box(26, 317, 437, 390);
        FocusTarget home = box(485, 67, 565, 147), company = box(595, 67, 675, 147);
        u.record("hc_search_history_list", box(26, 80, 437, 390), false, false, false);
        u.record("hc_search_go_home_btn", home, true, false, false);
        Frame frame = scan(u, company, home, last, first, input, back);
        order(frame, back, input, first, last, home, company);
        assert frame.inputAt(800, 400, 200, 40) == input;
    }

    private static void routes() {
        UcarTargets u = new UcarTargets();
        FocusTarget back = box(14, 17, 54, 57), start = box(22, 266, 278, 310);
        FocusTarget row = box(22, 65, 278, 134), time = box(34, 71, 266, 103);
        FocusTarget distance = box(34, 104, 266, 127), zoom = box(734, 10, 790, 66);
        u.record("hc_result_search_list", box(22, 65, 278, 254), false, false, false);
        u.record("hc_result_back_btn", back, true, false, false);
        u.record("hc_result_navi_btn", start, true, false, false);
        u.record("hc_common_scale_large_btn", zoom, true, false, false);
        u.record("", row, true, false, true);
        order(scan(u, zoom, start, distance, time, box(10, 10, 290, 65), back), back, row, start, zoom);
        FocusTarget left = box(22, 65, 140, 134), right = box(140, 65, 278, 134);
        order(scan(u, right, left, start), left, right, start);
        assert scan(u, time, distance, box(22, 65, 33, 134), start).boxes.size() == 4;
        assert scan(u, time, new FocusTarget(34, 104, 266, 127, true), start).boxes.size() == 3;
    }

    private static void exitDialog() {
        UcarTargets u = new UcarTargets();
        FocusTarget bar = box(8, 313, 361, 392);
        FocusTarget exit = box(8, 313, 184, 392), cancel = box(184, 313, 360, 392);
        u.record("hc_navi_exit_navi_bar_positive", exit, false, false, false);
        Frame partial = scan(u, bar);
        assert partial.boxes.equals(List.of(bar));
        u.record("car_projection_exit_navi_cancel", cancel, false, false, false);
        Frame dialog = scan(u, bar);
        order(dialog, exit, cancel);
        assert scan(u).status == SmartFocus.Status.EMPTY;
        assert scan(u, bar, box(220, 320, 350, 380)).boxes.contains(bar);
        SmartFocus focus = new SmartFocus(true);
        assert focus.update(dialog, 800, 400, 37, 352, 0, 0) == exit;
        assert focus.update(dialog, 800, 400, 96, 352, 1, 0) == cancel;
        assert cancel.x() == 272 && cancel.y() == 352 && focus.canTap(dialog);
        assert focus.update(dialog, 800, 400, 272, 352, -1, 0) == exit;
        assert exit.x() == 96 && exit.y() == 352 && !focus.canTap(partial);
        SmartFocus.Confirmation held = focus.hold(dialog, 0);
        assert held.valid(dialog, 100) && !held.valid(partial, 100);
        assert !held.valid(new Frame(8, dialog.boxes), 100) && !held.valid(dialog, 20_001);
        u.record("car_projection_exit_navi_cancel", box(150, 313, 360, 392), false, false, false);
        assert scan(u, bar).boxes.equals(List.of(bar));
    }

    public static void main(String[] args) {
        home();
        search();
        routes();
        exitDialog();
        System.out.println("UcarTargets tests passed");
    }
}
