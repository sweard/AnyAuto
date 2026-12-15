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
        SmartFocus focus = new SmartFocus();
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
        System.out.println("SmartFocus tests passed");
    }
}
