package com.mag.anyauto;

import java.util.regex.Pattern;

/** Same direction order as Mirror. Reject incomplete or ambiguous region maps. */
final class RailLayout {
    static final int UNKNOWN = -1, TOP = 0, BOTTOM = 1, LEFT = 2, RIGHT = 3;
    private static final Pattern REGION = Pattern.compile(
        "(?:\\{|, )(RAIL|FULLSCREEN)=RegionInfo\\{bounds=Rect\\((\\d{1,5}), (\\d{1,5}) - (\\d{1,5}), (\\d{1,5})\\)");
    record Box(int l, int t, int r, int b) {}
    static int parse(String line) {
        var m = REGION.matcher(line);
        Box bar = null, screen = null;
        while (m.find()) {
            Box box = new Box(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)),
                              Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5)));
            if (box.l >= box.r || box.t >= box.b) return UNKNOWN;
            if (m.group(1).equals("RAIL")) {
                if (bar != null) return UNKNOWN;
                bar = box;
            } else {
                if (screen != null) return UNKNOWN;
                screen = box;
            }
        }
        if (bar == null || screen == null || bar.l < screen.l || bar.t < screen.t
                || bar.r > screen.r || bar.b > screen.b) return UNKNOWN;
        if (bar.t == screen.t && bar.b == screen.b && 2*(bar.r-bar.l) < screen.r-screen.l) {
            if (bar.l == screen.l) return LEFT;
            if (bar.r == screen.r) return RIGHT;
        }
        if (bar.l == screen.l && bar.r == screen.r && 2*(bar.b-bar.t) < screen.b-screen.t) {
            if (bar.t == screen.t) return TOP;
            if (bar.b == screen.b) return BOTTOM;
        }
        return UNKNOWN;
    }
}
