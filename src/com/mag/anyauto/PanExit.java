package com.mag.anyauto;

import java.util.List;

/** One fresh DOWN on a control with no reachable neighbour below. */
final class PanExit {
    static boolean leave(List<FocusTarget> boxes, FocusTarget before, FocusTarget after) {
        return before != null && before.sameBox(after) && atBottom(boxes, before);
    }

    static boolean atBottom(List<FocusTarget> boxes, FocusTarget current) {
        if (current == null || boxes.size() < 2) return false;
        for (FocusTarget t : boxes) {
            if (t.sameBox(current))
                return FocusTarget.next(boxes, t.x(), t.y(), 0, 1) == null;
        }
        return false;
    }
}
