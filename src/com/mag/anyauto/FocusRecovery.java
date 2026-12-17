package com.mag.anyauto;

import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

/** Recovery follows smart focus. Only retry a service still enabled in Android settings. */
final class FocusRecovery {
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean pending;
    private static long nextAttempt;

    private static boolean wanted(Context c) {
        if (Build.VERSION.SDK_INT < 30 || AmapFocusService.current() != null) return false;
        ComponentName displayed = Mirror.displayedApp();
        return displayed == null ? Prefs.needsFocus(c)
                : Prefs.focus(c, displayed.getPackageName()) != FocusMode.FREE;
    }

    static void check(Context context) {
        Context c = context.getApplicationContext();
        main.post(() -> {
            if (pending || !wanted(c) || SystemClock.elapsedRealtime() < nextAttempt) return;
            pending = true;
            main.postDelayed(() -> {
                if (!wanted(c)) {
                    pending = false;
                    return;
                }
                new Thread(() -> retry(c), "anyauto-focus-reconnect").start();
            }, 3000);
        });
    }

    private static void retry(Context c) {
        boolean attempted = false;
        try {
            ComponentName own = new ComponentName(c, AmapFocusService.class);
            String enabled = Settings.Secure.getString(c.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (FocusSwitch.withoutOwn(enabled, own.flattenToString(), own.flattenToShortString()) == null) return;
            IDisplayService service = Shell.service();
            if (!wanted(c)) return;
            if (service != null) {
                attempted = true;
                service.reconnectFocus(c.getPackageName());
            }
        } catch (RemoteException | RuntimeException e) {
            Log.w("AnyAuto", "Focus recovery unavailable: " + e.getClass().getSimpleName());
            if (!attempted) return; // No recovery prompt if we could not read the user's setting.
        } finally {
            boolean tried = attempted;
            main.post(() -> {
                pending = false;
                if (tried) nextAttempt = SystemClock.elapsedRealtime() + 60_000;
            });
        }
        main.postDelayed(() -> {
            if (wanted(c)) Toast.makeText(c, c.getString(R.string.focus_reconnect),
                    Toast.LENGTH_LONG).show();
        }, 3000);
    }
}
