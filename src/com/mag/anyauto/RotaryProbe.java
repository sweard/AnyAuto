package com.mag.anyauto;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;

final class RotaryProbe {
    static long[] snapshot(long since) throws Exception {
        Process p = new ProcessBuilder("/system/bin/dumpsys","-t","1","activity","service",
                "com.google.android.projection.gearhead/.service.GearheadService")
                .redirectErrorStream(true).start();
        Handler watchdog = new Handler(Looper.getMainLooper());
        Runnable kill = () -> p.destroyForcibly();
        watchdog.postDelayed(kill, 1500);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()), 32768)) {
            ArrayList<RotaryRows.Sample> rows = new ArrayList<>();
            boolean found = false, lost = false;
            String line;
            while ((line = in.readLine()) != null) {
                if (line.contains("Dumping logs for the PROJECTION process")) found = true;
                if (!found) continue;
                if (line.contains("[ASSISTANT] Dumping the last ")) break;
                if (line.contains("CAR.PROJECTION.CAHI") && line.contains("TemplateNavigationService}")
                        && line.contains(".onWindowFocusChanged, focus=")) {
                    lost = line.contains("focus=false");
                }
                RotaryRows.Sample r = RotaryRows.parse(line);
                if (r != null && r.logged() >= since && rows.size() < 500) rows.add(r);
            }
            if (!found) return null;
            if (lost) return new long[]{0, RotaryRows.FOCUS_LOST, SystemClock.elapsedRealtime()};
            long[] out = new long[3*rows.size()];
            int i = 0;
            for (RotaryRows.Sample r : rows) {
                out[i++] = r.stamp(); out[i++] = r.delta(); out[i++] = r.logged();
            }
            return out;
        } finally {
            watchdog.removeCallbacks(kill);
            p.destroy();
        }
    }
}
