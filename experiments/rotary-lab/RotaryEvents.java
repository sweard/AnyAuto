package com.mag.anyauto;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public final class RotaryEvents extends AccessibilityService {
    static final String TAG = "RotaryLab";
    static RotaryEvents active;
    static boolean projecting;
    final Handler handler = new Handler(Looper.getMainLooper());
    String previous;
    final Runnable sample = new Runnable() {
        @Override public void run() {
            if (!projecting || active != RotaryEvents.this) return;
            StringBuilder state = new StringBuilder();
            var displays = getWindowsOnAllDisplays();
            for (int i = 0; i < displays.size(); i++) {
                if (displays.keyAt(i) == 0) continue;
                for (var w : displays.valueAt(i)) {
                    var root = w.getRoot(0);
                    if (root == null || !"com.google.android.projection.gearhead".contentEquals(
                            String.valueOf(root.getPackageName()))) continue;
                    var focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
                    Rect rect = new Rect();
                    if (focused != null) focused.getBoundsInScreen(rect);
                    state.append(' ').append(w.getDisplayId()).append('/').append(w.getId())
                         .append('=').append(rect.toShortString());
                }
            }
            String s = state.length() == 0 ? " none" : state.toString();
            if (!s.equals(previous)) Log.i(TAG, "AA external windows" + s);
            previous = s;
            handler.postDelayed(this, 300);
        }
    };
    static void setProjection(boolean on) {
        projecting = on;
        if (active == null) return;
        active.handler.removeCallbacks(active.sample);
        active.previous = null;
        if (on) active.handler.post(active.sample);
    }
    @Override protected void onServiceConnected() {
        AccessibilityServiceInfo info = getServiceInfo();
        info.setMotionEventSources(InputDevice.SOURCE_ROTARY_ENCODER);
        setServiceInfo(info);
        active = this;
        setProjection(projecting);
        Log.i(TAG, "connected sources=" + getServiceInfo().getMotionEventSources());
    }
    @Override public void onMotionEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER))
            Log.i(TAG,"motion action=" + e.getActionMasked() + " source=" + e.getSource()
                + " axis26=" + e.getAxisValue(MotionEvent.AXIS_SCROLL)
                + " axis9=" + e.getAxisValue(MotionEvent.AXIS_VSCROLL));
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        String pkg = String.valueOf(e.getPackageName());
        if (!pkg.equals("com.google.android.projection.gearhead") && !pkg.equals(getPackageName())) return;
        Rect r = new Rect();
        AccessibilityNodeInfo n = e.getSource();
        if (n != null) n.getBoundsInScreen(r);
        Log.i(TAG, "event " + (pkg.equals(getPackageName()) ? "control " : "host ")
            + AccessibilityEvent.eventTypeToString(e.getEventType())
            + " window=" + e.getWindowId() + " bounds=" + r.toShortString());
    }
    @Override public void onInterrupt() { Log.i(TAG,"interrupted"); }
    @Override public void onDestroy() {
        if (active == this) active = null;
        handler.removeCallbacks(sample);
        Log.i(TAG,"disconnected");
        super.onDestroy();
    }
}
