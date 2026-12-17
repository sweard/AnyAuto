package com.mag.anyauto;

import java.util.List;

import com.mag.anyauto.SmartFocus.Frame;
import com.mag.anyauto.SmartFocus.Status;

public class SmartFocusTest {
    // Locations from the 800x400 DHU view. The pointer starts closer to Bus than Search.
    private static final FocusTarget search = new FocusTarget(10, 170, 790, 223);
    private static final FocusTarget bus = new FocusTarget(193, 237, 251, 296);
    private static final FocusTarget taxi = new FocusTarget(370, 237, 430, 296);
    private static final Frame home = new Frame(7, List.of(bus, taxi, search));

    private static FocusTarget move(SmartFocus focus, Frame page, int dx, int dy) {
        return focus.update(page, 800, 400, 222, 258, dx, dy);
    }

    public static void main(String[] args) {
        SmartFocus focus = new SmartFocus(true);
        assert move(focus, home, 0, 0) == search;
        assert move(focus, home, 0, -1) == search; // edge keeps the frame
        assert move(focus, home, 0, 1) == taxi;
        assert move(focus, home, -1, 0) == bus;
        assert move(focus, home, -1, 0) == bus;
        assert focus.canTap(home);
        assert !focus.canTap(new Frame(8, home.boxes));
        assert !focus.canTap(new Frame(7, List.of(bus, taxi))); // page changed, same button bounds
        assert !focus.canTap(new Frame(7, List.of(search, taxi)));

        // Re-entering pan mode and returning from the editor must restore the map position.
        focus.clear();
        assert move(focus, home, 0, 0) == bus;
        FocusTarget editor = new FocusTarget(42, 178, 660, 213, true);
        Frame input = new Frame(7, List.of(search, editor));
        assert move(focus, input, 0, 0) == editor;
        focus.clear();
        assert move(focus, home, 0, 0) == bus;
        assert move(focus, home, 0, -1) == search;
        assert !focus.canTap(new Frame(7, List.of(new FocusTarget(10, 170, 790, 223, true))));

        assert focus.retry(Status.BUSY) && focus.selected() == search;
        assert !focus.canTap(new Frame(Status.BUSY));
        assert focus.retry(Status.EMPTY) && focus.selected() == search;
        assert !focus.retry(Status.EMPTY) && focus.selected() == null;
        assert !focus.canTap(home);
        assert move(focus, home, 0, 0) == search;
        assert focus.retry(Status.MISSING) && focus.selected() == null;
        assert !focus.canTap(home);
        assert move(focus, home, 0, 0) == search;
        assert focus.retry(Status.BLOCKED) && focus.selected() == null;

        // A bottom toolbar is not a search field. With no anchor start on the nearest control.
        Frame noSearch = new Frame(12, List.of(taxi, new FocusTarget(5, 345, 795, 400), bus));
        assert move(focus, noSearch, 0, 0) == bus;
        assert move(focus, home, 0, 1) == taxi;
        assert move(focus, new Frame(7, List.of(search, bus)), 0, 0) == search;
        assert move(focus, home, 0, 1) == taxi;
        focus.reset();
        assert move(focus, home, 0, 0) == search;
        SmartFocus generic = new SmartFocus(false);
        assert move(generic, home, 0, 0) == bus; // no search priority outside Amap
        assert generic.canTap(home);
        assert move(generic, home, 1, 0) == taxi;
        assert !generic.canTap(new Frame(7, List.of(bus, search)));
        assert !generic.canTap(new Frame(8, home.boxes));
        assert !generic.canTap(new Frame(Status.BLOCKED));
        FocusTarget narrow = new FocusTarget(216, 228, 228, 288);
        assert move(generic, new Frame(8, List.of(taxi, narrow)), 0, 0) == narrow;
        splitPanel();
        phoneKeyboard();
        idleConfirmation();
        System.out.println("SmartFocus tests passed");
    }

    private static void phoneKeyboard() {
        FocusTarget bar = new FocusTarget(20, 54, 390, 107);
        Frame map = new Frame(7, List.of(bus, bar));
        assert map.inputAt(800, 400, 206, 80) == bar;
        assert map.inputAt(800, 400, 327, 80) == null; // camera
        assert map.inputAt(800, 400, 366, 80) == null; // microphone
        assert map.inputAt(800, 400, bus.x(), bus.y()) == null;
        FocusTarget editor = new FocusTarget(64, 47, 220, 88, true);
        Frame field = new Frame(7, List.of(editor), false, editor);
        assert field.inputAt(800, 400, 105, 62) == editor;
        Frame shown = new Frame(7, field.boxes, true, editor);
        assert shown.inputAt(800, 400, 105, 62) == null;
        assert field.sameEditor(new Frame(7, field.boxes, false, new FocusTarget(64, 47, 220, 88, true)));
        assert !field.sameEditor(shown) && !shown.sameEditor(field);
        assert !field.sameEditor(new Frame(7, field.boxes)); // lost input focus
        assert !field.sameEditor(new Frame(8, field.boxes, false, editor));
        assert !field.sameEditor(new Frame(Status.BLOCKED));
        FocusTarget shifted = new FocusTarget(64, 147, 220, 188, true);
        assert !field.sameEditor(new Frame(7, List.of(shifted), false, shifted));
    }

    private static void idleConfirmation() {
        SmartFocus focus = new SmartFocus(true);
        assert focus.hold(home, 10_000) == null;
        assert move(focus, home, 0, 0) == search;
        SmartFocus.Confirmation confirm = focus.hold(home, 10_000);
        assert confirm != null;
        assert confirm.valid(home, 14_000);
        assert confirm.valid(new Frame(7, List.of(bus, taxi,
                new FocusTarget(10, 170, 790, 223))), 29_999);
        assert !confirm.valid(home, 30_000);
        assert !confirm.valid(new Frame(9, home.boxes), 15_000);
        assert !confirm.valid(new Frame(7, List.of(bus, taxi)), 15_000);
        assert !confirm.valid(new Frame(7, List.of(bus, new FocusTarget(373, 237, 433, 296), search)), 15_000);
        for (Status status : List.of(Status.MISSING, Status.BUSY, Status.BLOCKED, Status.EMPTY)) {
            assert !confirm.valid(new Frame(status), 13_000);
        }
        assert move(focus, home, 0, 1) == taxi;
        assert !confirm.valid(home, 16_000);
        SmartFocus.Confirmation next = focus.hold(home, 17_000);
        focus.clear();
        assert !next.valid(home, 18_000);
    }

    private static void splitPanel() {
        SmartFocus focus = new SmartFocus(true);
        FocusTarget divider = new FocusTarget(388, 190, 400, 236);
        FocusTarget button = new FocusTarget(175, 120, 235, 163);
        FocusTarget camera = new FocusTarget(317, 69, 339, 90);
        FocusTarget row = new FocusTarget(20, 182, 390, 234);
        for (int w : new int[]{370, 399, 400, 780}) {
            FocusTarget bar = new FocusTarget(20, 54, 20 + w, 107);
            FocusTarget below = w == 780 ? new FocusTarget(380, 120, 440, 163) : button;
            Frame split = new Frame(3, List.of(divider, row, camera, below, bar));
            assert focus.update(split, 800, 400, 400, 200, 0, 0) == bar;
            assert focus.canTap(split);
            assert move(focus, split, 0, 1) == below;
            focus.clear();
            assert move(focus, split, 0, 0) == below;
            assert move(focus, split, 0, -1) == bar;
            assert !focus.canTap(new Frame(3, List.of(divider, button, row)));
            focus.reset();
        }
        FocusTarget editor = new FocusTarget(68, 45, 376, 91, true);
        assert move(focus, new Frame(4, List.of(editor, search)), 0, 0) == editor;
        FocusTarget right = new FocusTarget(410, 54, 780, 107);
        assert move(focus, new Frame(5, List.of(button, right)), 0, 0) == right;
        Frame noSearch = new Frame(6, List.of(divider, button));
        assert focus.update(noSearch, 800, 400, 400, 200, 0, 0) == button;
        assert move(focus, noSearch, 1, 0) == divider;
        assert move(focus, new Frame(7, List.of(divider)), 0, 0) == divider;
        assert focus.update(new Frame(8, List.of(button, row)), 800, 400, 205, 140, 0, 0) == button;
    }
}
