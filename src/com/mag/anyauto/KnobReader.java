package com.mag.anyauto;

import android.os.SystemClock;
import java.util.ArrayList;
import java.util.List;

/** Adaptive polling ends after 20 seconds. Only fresh input may start a new session. */
final class KnobReader extends Thread {
    interface Handler { void turn(KnobReader reader, List<RotaryRows.Sample> turns); }
    final int display;
    final IDisplayService service;
    private final Handler handler;
    private final long start;
    private final boolean fromIdle;
    private volatile boolean stopped;
    private final Object signal = new Object();
    private long activity;
    private boolean pendingHint;
    private boolean nudged;

    KnobReader(int display, IDisplayService service, long observed, Handler handler) {
        super("AA-rotary");
        this.display = display;
        this.service = service;
        this.handler = handler;
        fromIdle = observed > 0;
        activity = SystemClock.elapsedRealtime();
        start = fromIdle ? observed - 180 : activity;
    }

    // Close the race between the last slow poll and the 20 s cutoff.
    boolean hint() {
        synchronized (signal) {
            if (stopped || !isAlive()) return false;
            pendingHint = true;
            signal.notifyAll();
            return true;
        }
    }

    boolean running() { return isAlive() && !stopped; }

    // A verified nudge can race the one-off rotation check. Keep the reader
    // active even when the host snapshot only contained the direction key.
    void wake() {
        synchronized (signal) {
            nudged = true;
            activity = SystemClock.elapsedRealtime();
            signal.notifyAll();
        }
    }

    void cancel() { stopped = true; interrupt(); }

    @Override public void run() {
        RotaryRows filter = new RotaryRows(start);
        boolean first = true;
        int failed = 0;
        try {
            while (!stopped) {
                boolean verify = fromIdle && first;
                first = false;
                synchronized (signal) {
                    if (SystemClock.elapsedRealtime() - activity >= 20_000L) {
                        if (!pendingHint) {
                            stopped = true;
                            break;
                        }
                        nudged = false;
                        verify = true;
                    }
                    pendingHint = false;
                }
                if (verify) sleep(30);
                long[] data = service.rotarySnapshot(display, start, verify);
                long now = SystemClock.elapsedRealtime();
                if (stopped) break;
                if (verify && data == null) {
                    stopped = true;
                    break;
                }
                if (data == null) {
                    if (++failed >= 3) break;
                    sleep(400);
                    continue;
                }
                failed = 0;
                var rows = new ArrayList<RotaryRows.Sample>();
                for (int i = 0; i + 2 < data.length; i += 3)
                    rows.add(new RotaryRows.Sample(data[i], (int)data[i + 1], data[i + 2]));
                var turns = filter.accept(rows, now);
                if (verify) {
                    turns.removeIf(t -> Math.abs(t.delta()) != 1);
                    if (turns.isEmpty()) {
                        synchronized (signal) {
                            if (nudged) continue;
                            if (!pendingHint) { stopped = true; break; }
                            activity = 0;
                        }
                        continue;
                    }
                }
                if (!turns.isEmpty() && !stopped) handler.turn(this, turns);
                if (turns.size() == 1 && turns.get(0).delta() == RotaryRows.FOCUS_LOST) break;
                synchronized (signal) {
                    if (!turns.isEmpty()) activity = now;
                    long quiet = now - activity;
                    int period = quiet < 800 ? 65 : quiet < 2500 ? 135 : 265;
                    if (!stopped && !pendingHint) signal.wait(period);
                }
            }
        } catch (InterruptedException done) {
            interrupt();
        } catch (android.os.RemoteException | SecurityException unavailable) {
            // Normal pan nudges still arrive through SurfaceCallback.
        }
    }
}
