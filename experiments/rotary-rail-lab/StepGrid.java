package com.mag.anyauto;

import java.util.Arrays;
import java.util.List;

final class StepGrid {
    // Fixed display coordinates. The input tree deliberately has a different order.
    final List<FocusTarget> visual = Arrays.asList(
        new FocusTarget(92,90,245,150), new FocusTarget(298,84,457,144),
        new FocusTarget(510,88,670,148), new FocusTarget(94,166,326,226),
        new FocusTarget(431,164,670,224), new FocusTarget(92,242,245,302),
        new FocusTarget(301,246,460,306), new FocusTarget(510,240,670,300));
    final SmartFocus.Frame frame = new SmartFocus.Frame(1, Arrays.asList(
        visual.get(4),visual.get(7),visual.get(1),visual.get(5),
        visual.get(0),visual.get(2),visual.get(6),visual.get(3)), false, null, 0);
    final SmartFocus focus = new SmartFocus(false);

    StepGrid() { focus.update(frame,800,400,160,120,0,0); }
    String selected() { return label(focus.selected()); }
    String label(FocusTarget t) { return String.valueOf((char) ('A' + visual.indexOf(t))); }
    void step(int dx, int dy) {
        FocusTarget t = focus.selected();
        focus.update(frame,800,400,t.x(),t.y(),dx,dy);
    }
}
