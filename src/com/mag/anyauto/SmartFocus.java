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
        final boolean phoneIme;
        final FocusTarget focusedEditor;
        final int splitX;

        Frame(int window, List<FocusTarget> boxes) {
            this(window, boxes, false, null);
        }

        Frame(int window, List<FocusTarget> boxes, boolean phoneIme, FocusTarget focusedEditor) {
            this(window, boxes, phoneIme, focusedEditor, StepOrder.SPATIAL);
        }

        Frame(int window, List<FocusTarget> boxes, boolean phoneIme, FocusTarget focusedEditor, int splitX) {
            this.window = window;
            this.boxes = boxes;
            this.phoneIme = phoneIme;
            this.focusedEditor = focusedEditor;
            this.splitX = splitX;
            status = boxes.isEmpty() ? Status.EMPTY : Status.READY;
        }

        Frame(Status status) {
            this.status = status;
            window = -1;
            boxes = Collections.emptyList();
            phoneIme = false;
            focusedEditor = null;
            splitX = StepOrder.SPATIAL;
        }

        FocusTarget inputAt(int width, int height, int x, int y) {
            if (phoneIme || status != Status.READY) return null;
            for (FocusTarget t : boxes) if (t.editor && t.contains(x, y)) return t;
            FocusTarget bar = searchBar(this, width, height);
            // Only the middle of the bar. The camera and microphone are separate actions.
            return bar != null && bar.contains(x, y) && Math.abs(x - bar.x()) <= (bar.right - bar.left) / 4
                    ? bar : null;
        }

        boolean sameEditor(Frame other) {
            return !phoneIme && !other.phoneIme && window == other.window && focusedEditor != null
                    && focusedEditor.sameBox(other.focusedEditor);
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
    private final boolean amap;

    SmartFocus(boolean amap) { this.amap = amap; }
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
                && history.get(0).matches(window, amap ? searchBar(fresh, pageWidth, pageHeight) : null);
    }

    // A stale template must never confirm a different control, even within the same window.
    final class Confirmation {
        private final Frame original;
        private final FocusTarget target = selected;
        private final long expires;

        private Confirmation(Frame frame, long now) {
            original = frame;
            expires = now + 20_000;
        }

        boolean valid(Frame fresh, long now) {
            if (now >= expires || selected != target || !canTap(fresh)
                    || fresh.boxes.size() != original.boxes.size()) return false;
            for (int i = 0; i < fresh.boxes.size(); i++) {
                if (!fresh.boxes.get(i).sameBox(original.boxes.get(i))) return false;
            }
            return true;
        }
    }

    Confirmation hold(Frame fresh, long now) {
        return canTap(fresh) ? new Confirmation(fresh, now) : null;
    }

    // A failed read may keep the outline briefly, never permission to tap old coordinates.
    boolean retry(Status status) {
        if (status == Status.BLOCKED || status == Status.MISSING) selected = null;
        if (++failures <= 2) return true;
        selected = null;
        return false;
    }

    static boolean searchShape(FocusTarget t, int width, int height) {
        int w = t.right - t.left, h = t.bottom - t.top;
        // Landscape Amap puts search in a side panel (370 of 800 px on the DHU).
        boolean panel = width > height && t.y() <= height / 3
                && w >= width / 3 && (t.left <= width / 8 || t.right >= width * 7 / 8);
        return t.y() <= height * 3 / 5 && (w >= width / 2 || panel)
                && w >= 4 * h && h <= height / 4;
    }

    private static FocusTarget searchBar(Frame frame, int width, int height) {
        FocusTarget search = null;
        for (FocusTarget t : frame.boxes) {
            if (searchShape(t, width, height) && (search == null || (t.editor && !search.editor)
                    || (t.editor == search.editor && t.y() < search.y()))) search = t;
        }
        return search;
    }

    FocusTarget update(Frame frame, int width, int height, int x, int y, int dx, int dy) {
        if (frame.status != Status.READY) throw new IllegalArgumentException("No controls");
        failures = 0;
        pageWidth = width;
        pageHeight = height;
        FocusTarget search = amap ? searchBar(frame, width, height) : null;
        FocusTarget nearest = null;
        long distance = Long.MAX_VALUE;
        for (FocusTarget t : frame.boxes) {
            // A narrow divider near the centre must not beat a real button at first entry.
            // Keep it in the frame for manual moves and for restoring an explicit selection.
            if (amap && t.bottom - t.top >= 3 * (t.right - t.left) && !t.editor) continue;
            long a = t.x() - x, b = t.y() - y;
            if (a * a + b * b < distance) {
                distance = a * a + b * b;
                nearest = t;
            }
        }
        if (nearest == null) nearest = frame.boxes.get(0);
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
            FocusTarget next = dx != 0 && frame.splitX != StepOrder.SPATIAL
                    ? StepOrder.adjacent(frame.boxes, current, dx, frame.splitX)
                    : FocusTarget.next(frame.boxes, current.x(), current.y(), dx, dy);
            if (next != null) current = next;
        }
        window = frame.window;
        selected = current;
        history.add(0, new Position(window, search, selected));
        if (history.size() > 4) history.remove(history.size() - 1);
        return selected;
    }
}
