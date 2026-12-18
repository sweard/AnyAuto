package com.mag.anyauto;

import android.os.SystemClock;
import java.util.ArrayList;
import java.util.List;

/** Keep blocking Shizuku reads off the mirror worker. Only movements can come from this reader. */
final class KnobReader extends Thread {
    interface Handler { void turn(KnobReader reader, List<RotaryRows.Sample> turns); }
    final int display;
    final IDisplayService service;
    private final Handler handler;
    private final long start = SystemClock.elapsedRealtime();
    private volatile boolean stopped;
    KnobReader(int display, IDisplayService service, Handler handler) {
        super("AA-rotary");
        this.display = display;
        this.service = service;
        this.handler = handler;
    }
    void cancel() { stopped = true; interrupt(); }
    @Override public void run() {
        RotaryRows filter = new RotaryRows(start);
        int failed = 0;
        try {
            while (!stopped) {
                long[] data = service.rotarySnapshot(display, start);
                long now = SystemClock.elapsedRealtime();
                if (stopped) break;
                if (data == null) {
                    if (++failed >= 3) break;
                    sleep(400);
                    continue;
                }
                failed = 0;
                var rows = new ArrayList<RotaryRows.Sample>();
                for (int i = 0; i + 2 < data.length; i += 3)
                    rows.add(new RotaryRows.Sample(data[i], (int) data[i + 1], data[i + 2]));
                var turns = filter.accept(rows, now);
                if (!turns.isEmpty() && !stopped) handler.turn(this, turns);
                sleep(65);
            }
        } catch (InterruptedException done) {
            interrupt();
        } catch (android.os.RemoteException | SecurityException unavailable) {
            // Normal pan nudges still arrive through SurfaceCallback.
        }
    }
}
