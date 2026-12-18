package com.mag.anyauto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class StepOrder {
    // Resolve the row anchor first, avoiding pairwise fuzzy comparisons in a comparator.
    static FocusTarget adjacent(List<FocusTarget> boxes, FocusTarget current, int dx) {
        ArrayList<FocusTarget> ordered = new ArrayList<>(boxes);
        ordered.sort(Comparator.comparingInt(FocusTarget::y).thenComparingInt(FocusTarget::x));
        for (int start = 0; start < ordered.size();) {
            FocusTarget anchor = ordered.get(start);
            int end = start + 1;
            while (end < ordered.size()) {
                FocusTarget item = ordered.get(end);
                int height = Math.min(item.bottom - item.top, anchor.bottom - anchor.top);
                if (2 * (item.y() - anchor.y()) > height) break;
                end++;
            }
            ordered.subList(start, end).sort(Comparator.comparingInt(FocusTarget::x)
                    .thenComparingInt(FocusTarget::y));
            start = end;
        }
        for (int i = 0; i < ordered.size(); i++) {
            if (!ordered.get(i).sameBox(current)) continue;
            int next = i + Integer.signum(dx);
            return next < 0 || next >= ordered.size() ? current : ordered.get(next);
        }
        return current;
    }
}
