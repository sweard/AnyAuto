package com.mag.anyauto;

import android.os.IBinder;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.regex.Pattern;

/** Block on host-only hints. Only recent, verified host movements may wake the pointer. */
final class IdleSignal extends Thread implements IBinder.DeathRecipient {
    private static final Pattern KEY = Pattern.compile(
        "Received keycode \\{keycode:(19|20|21|22), down:true, metastate:0, longpress:false\\} on display CarDisplayId\\{displayId=0\\}, flags 0, repeatCount 0");
    final INudge target;
    private final int uid;
    private final String owner;
    private volatile boolean cancelled;
    private volatile Process stream;

    IdleSignal(INudge target, int uid, String owner) {
        super("AA-idle-signal");
        this.target = target;
        this.uid = uid;
        this.owner = owner;
    }

    @Override public void binderDied() { cancel(); }
    void cancel() {
        cancelled = true;
        Process p = stream;
        if (p != null) p.destroyForcibly();
    }

    @Override public void run() {
        boolean linked = false;
        try {
            target.asBinder().linkToDeath(this, 0);
            linked = true;
            long armed = SystemClock.elapsedRealtime(), last = -1, hint = -1;
            stream = new ProcessBuilder("/system/bin/logcat", "-b", "main", "--uid=" + uid,
                    "-T", "1", "-v", "raw", "-s", "CAR.CAM:I", "AccessibilityDelegate:W").start();
            if (cancelled) return;
            try (var in = new BufferedReader(new InputStreamReader(stream.getInputStream()))) {
                String line;
                while (!cancelled && (line = in.readLine()) != null) {
                    // The warning is not an input event. Never derive a direction or a click from it.
                    if (line.startsWith("Drawing order is not available")) {
                        long at = SystemClock.elapsedRealtime();
                        if (at - hint >= 80) {
                            hint = at;
                            target.rotationHint(at);
                        }
                        continue;
                    }
                    var m = KEY.matcher(line);
                    if (!m.find()) continue;
                    int dir = Integer.parseInt(m.group(1)) - 19;
                    long at = SystemClock.elapsedRealtime();
                    Thread.sleep(35);
                    if (cancelled) break;
                    long[] rows = RotaryProbe.snapshot(Math.max(armed, at - 350), owner);
                    if (rows == null) continue;
                    for (int i = 0; i + 2 < rows.length; i += 3) {
                        if (rows[i + 1] != RotaryRows.NUDGE + dir || rows[i] <= last || cancelled) continue;
                        long dt = SystemClock.elapsedRealtime() - rows[i + 2];
                        if (dt < 0 || dt > 450) continue;
                        last = rows[i];
                        target.direction(dir, rows[i + 2]);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            // Host logging is optional. SurfaceCallback remains available.
        } finally {
            cancel();
            if (linked) target.asBinder().unlinkToDeath(this, 0);
        }
    }
}
