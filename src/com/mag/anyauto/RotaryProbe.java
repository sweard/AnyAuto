package com.mag.anyauto;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;

final class RotaryProbe {
    static final String HOST = "com.google.android.projection.gearhead";

    private interface Read<T> { T from(BufferedReader in) throws Exception; }

    private static <T> T read(Read<T> query) throws Exception {
        Process p = new ProcessBuilder("/system/bin/dumpsys","-t","1","activity","service",
                HOST + "/.service.GearheadService")
                .redirectErrorStream(true).start();
        Handler watchdog = new Handler(Looper.getMainLooper());
        Runnable kill = () -> p.destroyForcibly();
        watchdog.postDelayed(kill, 1500);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()), 32768)) {
            return query.from(in);
        } finally {
            watchdog.removeCallbacks(kill);
            p.destroy();
        }
    }

    private static boolean showing(String line, String owner) {
        return line.contains("activeProjectionApps:") && line.contains(
                "ComponentInfo{" + owner + "/com.mag.anyauto.car.AnyAutoService}");
    }

    static int railDirection(String owner) throws Exception {
        return read(in -> {
            boolean active = false, seen = false;
            int direction = RailLayout.UNKNOWN;
            String line;
            while ((line = in.readLine()) != null) {
                if (showing(line, owner)) active = true;
                if (line.trim().startsWith("regionInfoMap:")) {
                    if (seen) return RailLayout.UNKNOWN;
                    seen = true;
                    direction = RailLayout.parse(line);
                }
            }
            return active ? direction : RailLayout.UNKNOWN;
        });
    }

    // Only a wake-up needs the longer dump with the foreground app and system rail.
    static long[] snapshot(long since, String owner) throws Exception {
        return read(in -> {
            ArrayList<RotaryRows.Sample> rows = new ArrayList<>();
            boolean found = false, lost = false, active = false;
            String line;
            while ((line = in.readLine()) != null) {
                if (line.contains("Dumping logs for the PROJECTION process")) found = true;
                if (!found) continue;
                if (owner != null) {
                    if (line.contains("focused, hasWindowFocus")) return null;
                    if (showing(line, owner)) active = true;
                } else if (line.contains("[ASSISTANT] Dumping the last ")) break;
                if (line.contains("CAR.PROJECTION.CAHI") && line.contains("TemplateNavigationService}")
                        && line.contains(".onWindowFocusChanged, focus=")) {
                    lost = line.contains("focus=false");
                }
                RotaryRows.Sample r = RotaryRows.parse(line);
                if (r != null && r.logged() >= since && rows.size() < 500) rows.add(r);
            }
            if (!found || (owner != null && (!active || lost))) return null;
            if (lost) return new long[]{0, RotaryRows.FOCUS_LOST, SystemClock.elapsedRealtime()};
            long[] out = new long[3*rows.size()];
            int i = 0;
            for (RotaryRows.Sample r : rows) {
                out[i++] = r.stamp(); out[i++] = r.delta(); out[i++] = r.logged();
            }
            return out;
        });
    }
}
