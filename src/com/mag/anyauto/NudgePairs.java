package com.mag.anyauto;

import java.util.ArrayDeque;

/** Match each host scroll to at most one verified key, including delayed callbacks. */
final class NudgePairs {
    private record Entry(int dir, long when, boolean nativeScroll) {}
    private final ArrayDeque<Entry> queue = new ArrayDeque<>();
    boolean take(int dir, long when, boolean nativeScroll) {
        var it = queue.iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (when - entry.when > 450) { it.remove(); continue; }
            if (entry.dir == dir && entry.nativeScroll != nativeScroll
                    && Math.abs(entry.when - when) < 180) {
                it.remove();
                return false;
            }
        }
        queue.add(new Entry(dir,when,nativeScroll));
        return true;
    }
}
