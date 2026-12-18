package com.mag.anyauto;

import java.util.List;

/** Only a fresh nudge at the edge can return focus to the system rail. */
final class PanExit {
    static boolean leave(List<FocusTarget> boxes, FocusTarget before, FocusTarget after,
                         int dir, int rail) {
        if (dir != rail || before == null || !before.sameBox(after) || boxes.size() < 2) return false;
        for (FocusTarget t : boxes) {
            if (!t.sameBox(before)) continue;
            // Horizontal traversal has already clamped at the first or last target.
            if (rail == RailLayout.LEFT || rail == RailLayout.RIGHT) return true;
            if (rail != RailLayout.TOP && rail != RailLayout.BOTTOM) return false;
            int dy = rail == RailLayout.TOP ? -1 : 1;
            return FocusTarget.next(boxes, t.x(), t.y(), 0, dy) == null;
        }
        return false;
    }
}
