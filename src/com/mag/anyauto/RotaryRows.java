package com.mag.anyauto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Android Auto 18.1 on X9U at 160 and 220 dpi, rows are oldest first. */
final class RotaryRows {
    // Rotary steps are +/-1. Nudges use Mirror's UP, DOWN, LEFT, RIGHT order.
    static final int NUDGE = 10;
    static final int FOCUS_LOST = NUDGE + 4;
    static final int MAX_AGE_MS = 500;
    private static final Pattern ROW = Pattern.compile(
            "CarApp\\.H : Received interaction event: RotaryScroll\\(event=RotaryScrollEvent\\(verticalScrollPixels=(-?(?:64|88)(?:\\.0+)?),[^\\n]*?uptimeMillis=(\\d+),deviceId=0\\), timeMillis=(\\d+)\\)");
    record Sample(long stamp, int delta, long logged) {}
    private static final Pattern DIRECTION = Pattern.compile(
            "action=ACTION_DOWN, keyCode=KEYCODE_SYSTEM_NAVIGATION_(UP|DOWN|LEFT|RIGHT),.*?repeatCount=0, eventTime=(\\d+),.*?deviceId=0,.*?timeMillis=(\\d+)\\)");
    static Sample parse(String line) {
        if (line.contains("CarApp.H : Received interaction event: Key(")) {
            Matcher key = DIRECTION.matcher(line);
            if (!key.find()) return null;
            int delta = switch (key.group(1)) {
                case "UP" -> NUDGE;
                case "DOWN" -> NUDGE + 1;
                case "LEFT" -> NUDGE + 2;
                default -> NUDGE + 3;
            };
            return new Sample(Long.parseLong(key.group(2)), delta, Long.parseLong(key.group(3)));
        }
        if (!line.contains("RotaryScrollEvent(")) return null;
        Matcher m = ROW.matcher(line);
        if (!m.find()) return null;
        return new Sample(Long.parseLong(m.group(2)), m.group(1).startsWith("-") ? -1 : 1,
                Long.parseLong(m.group(3)));
    }

    private List<Sample> last = Collections.emptyList();
    private int partial;
    private Sample first;
    private long lastKey = -1;
    private final long start;
    RotaryRows(long start) { this.start = start; }

    List<Sample> accept(List<Sample> rows, long now) {
        // This is a snapshot of the host state, not a key with a monotonic timestamp.
        if (rows.size() == 1 && rows.get(0).delta == FOCUS_LOST) {
            last = Collections.emptyList();
            partial = 0;
            return rows;
        }
        var result = new ArrayList<Sample>();
        int n = Math.min(rows.size(), last.size());
        while (n > 0 && !last.subList(last.size() - n, last.size()).equals(rows.subList(0, n))) n--;
        boolean gap = !last.isEmpty() && n == 0;
        last = rows;
        if (gap) { partial = 0; return result; }
        for (int i = n; i < rows.size(); i++) {
            Sample r = rows.get(i);
            if (r.logged < start || now - r.logged > MAX_AGE_MS || r.logged > now) {
                partial = 0;
                continue;
            }
            if (r.delta >= NUDGE) {
                if (r.stamp > lastKey) result.add(r);
                lastKey = Math.max(lastKey, r.stamp);
                continue;
            }
            if (partial == 0 || r.stamp != first.stamp || r.delta != first.delta) {
                partial = 0;
                first = r;
            }
            // This host logs each detent three times, sometimes across two snapshots.
            if (++partial == 3) {
                result.add(first);
                partial = 0;
            }
        }
        return result;
    }
}
