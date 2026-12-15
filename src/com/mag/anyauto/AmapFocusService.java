package com.mag.anyauto;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Optional read-only hit testing for Amap. Input still goes through Mirror's normal pointer. */
public final class AmapFocusService extends AccessibilityService {
    static final String AMAP = "com.autonavi.minimap";
    private static volatile AmapFocusService active;
    private final ExecutorService reader = Executors.newSingleThreadExecutor();
    private Future<List<FocusTarget>> pending;

    @Override protected void onServiceConnected() { active = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        if (active == this) active = null;
        reader.shutdownNow();
        super.onDestroy();
    }

    static AmapFocusService current() { return active; }

    // Called only from the pointer worker. Never block it indefinitely on another app, or
    // queue up obsolete queries when a view provider is unresponsive.
    synchronized List<FocusTarget> targets(int id, int width, int height, int dpi) {
        if (id <= Display.DEFAULT_DISPLAY || Build.VERSION.SDK_INT < 30 || active != this
                || (pending != null && !pending.isDone())) return Collections.emptyList();
        try {
            pending = reader.submit(() -> scan(id, width, height, dpi));
            return pending.get(180, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException
                | java.util.concurrent.RejectedExecutionException ignored) {
            // The window or service disappeared, or Amap is busy. Use the free pointer.
        }
        return Collections.emptyList();
    }

    private List<FocusTarget> scan(int id, int width, int height, int dpi) {
        List<AccessibilityWindowInfo> windows = getWindowsOnAllDisplays().get(id);
        if (windows == null) return Collections.emptyList();
        // Topmost application window only. Never select a button behind a dialog or keyboard.
        for (AccessibilityWindowInfo w : windows) {
            if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) break;
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null || !AMAP.equals(String.valueOf(root.getPackageName()))) break;
            Scan scan = new Scan(width, height, dpi);
            scan.visit(root, 0);
            return scan.boxes;
        }
        return Collections.emptyList();
    }

    private static final class Scan {
        final int width, height, minSize;
        final List<FocusTarget> boxes = new ArrayList<>();
        final long until = SystemClock.uptimeMillis() + 140;
        int remaining = 600;

        Scan(int width, int height, int dpi) {
            this.width = width;
            this.height = height;
            minSize = Math.max(1, 12 * dpi / 160);
        }

        void visit(AccessibilityNodeInfo node, int depth) {
            if (depth > 40 || node.isPassword() || !AMAP.equals(String.valueOf(node.getPackageName()))) return;
            if (node.isVisibleToUser() && node.isEnabled() && (node.isClickable() || node.isEditable())) {
                Rect r = new Rect();
                node.getBoundsInScreen(r);
                if (r.intersect(0, 0, width, height) && r.width() >= minSize && r.height() >= minSize
                        && r.width() * (long) r.height() < width * (long) height / 3) {
                    boxes.add(new FocusTarget(r.left, r.top, r.right, r.bottom));
                }
            }
            int count = node.getChildCount();
            for (int i = 0; i < count; i++) {
                if (--remaining < 0 || SystemClock.uptimeMillis() >= until) return;
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) visit(child, depth + 1);
            }
        }
    }
}
