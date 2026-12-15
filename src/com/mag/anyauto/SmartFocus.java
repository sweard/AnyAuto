package com.mag.anyauto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Per-mirror focus, in virtual display coordinates. Never retains nodes or search text. */
final class SmartFocus {
    enum Status { READY, BUSY, MISSING, BLOCKED, EMPTY }

    static final class Frame {
        final int window;
        final List<FocusTarget> boxes;
        final Status status;

        Frame(int window, List<FocusTarget> boxes) {
            this.window = window;
            this.boxes = boxes;
            status = boxes.isEmpty() ? Status.EMPTY : Status.READY;
        }

        Frame(Status status) {
            this.status = status;
            window = -1;
            boxes = Collections.emptyList();
        }

        FocusTarget match(FocusTarget target) {
            for (FocusTarget t : boxes) if (t.sameBox(target)) return t;
            return null;
        }
    }

    // Keep the last position on a few recent layouts, including the map behind search.
    private static final class Position {
        final int window;
        final FocusTarget search, target;

        Position(int window, FocusTarget search, FocusTarget target) {
            this.window = window;
            this.search = search;
            this.target = target;
        }

        boolean matches(int id, FocusTarget anchor) {
            return window == id && (search == null ? anchor == null : search.sameBox(anchor));
        }
    }

    private final List<Position> history = new ArrayList<>();
    private int window = -1;
    private int pageWidth, pageHeight;
    private int failures;
    private FocusTarget selected;

    FocusTarget selected() { return selected; }

    void clear() {
        selected = null;
        window = -1;
        failures = 0;
    }

    void reset() {
        clear();
        history.clear();
    }

    boolean canTap(Frame fresh) {
        return selected != null && window == fresh.window && fresh.match(selected) != null
                && history.get(0).matches(window, searchBar(fresh, pageWidth, pageHeight));
    }

    // A failed read may keep the outline briefly, never permission to tap old coordinates.
    boolean retry(Status status) {
        if (status == Status.BLOCKED || status == Status.MISSING) selected = null;
        if (++failures <= 2) return true;
        selected = null;
        return false;
    }

    private static FocusTarget searchBar(Frame frame, int width, int height) {
        FocusTarget search = null;
        for (FocusTarget t : frame.boxes) {
            // Amap's home search is a wide clickable bar. On the search page prefer the editor.
            int w = t.right - t.left, h = t.bottom - t.top;
            if (t.y() <= height * 3 / 5 && w >= width / 2 && w >= 4 * h && h <= height / 4
                    && (search == null || (t.editor && !search.editor)
                    || (t.editor == search.editor && t.y() < search.y()))) search = t;
        }
        return search;
    }

    FocusTarget update(Frame frame, int width, int height, int x, int y, int dx, int dy) {
        if (frame.status != Status.READY) throw new IllegalArgumentException("No controls");
        failures = 0;
        pageWidth = width;
        pageHeight = height;
        FocusTarget search = searchBar(frame, width, height);
        FocusTarget nearest = null;
        long distance = Long.MAX_VALUE;
        for (FocusTarget t : frame.boxes) {
            long a = t.x() - x, b = t.y() - y;
            if (a * a + b * b < distance) {
                distance = a * a + b * b;
                nearest = t;
            }
        }
        FocusTarget current = null;
        for (int i = 0; i < history.size(); i++) {
            Position pos = history.get(i);
            if (pos.matches(frame.window, search)) {
                history.remove(i);
                current = frame.match(pos.target);
                break;
            }
        }
        if (current == null) current = search != null ? search : nearest;
        if (dx != 0 || dy != 0) {
            FocusTarget next = FocusTarget.next(frame.boxes, current.x(), current.y(), dx, dy);
            if (next != null) current = next;
        }
        window = frame.window;
        selected = current;
        history.add(0, new Position(window, search, selected));
        if (history.size() > 4) history.remove(history.size() - 1);
        return selected;
    }
}
