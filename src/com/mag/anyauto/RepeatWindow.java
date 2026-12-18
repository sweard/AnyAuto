package com.mag.anyauto;

/** A short confirmation session tied to one focus layout. Uses elapsedRealtime. */
final class RepeatWindow {
    static final long IDLE = 3000;
    private long deadline;
    private SmartFocus.Confirmation confirmation;

    RepeatWindow(SmartFocus focus, SmartFocus.Frame frame, long now) {
        renew(focus, frame, now);
    }

    boolean valid(SmartFocus.Frame frame, long now) {
        return now < deadline && confirmation != null && !frame.phoneIme
                && frame.status == SmartFocus.Status.READY && frame.splitX != StepOrder.SPATIAL
                && confirmation.valid(frame, now);
    }

    void renew(SmartFocus focus, SmartFocus.Frame frame, long now) {
        confirmation = focus.hold(frame, now);
        deadline = now + IDLE;
    }

    long remaining(long now) { return Math.max(0, deadline - now); }
}
