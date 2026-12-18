package com.mag.anyauto;

import android.content.Intent;
import android.graphics.*;
import android.util.Log;
import android.view.Surface;
import androidx.car.app.*;
import androidx.car.app.model.*;
import androidx.car.app.navigation.model.NavigationTemplate;
import androidx.car.app.validation.HostValidator;
import androidx.core.graphics.drawable.IconCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;


public final class RotaryCar extends CarAppService {
    @Override public HostValidator createHostValidator() {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR;
    }

    @Override public Session onCreateSession(SessionInfo info) {
        return new Session() {
            @Override public Screen onCreateScreen(Intent intent) { return new Lab(getCarContext()); }
        };
    }

    static final class Lab extends Screen implements SurfaceCallback {
        final StepGrid grid = new StepGrid();
        Surface surface;
        boolean pan, suspended, guard;
        int side = -1;
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());

        void readLayout() {
            side = -1;
            try (var f = getCarContext().openFileInput("layout")) {
                side = RailLayout.parse(new String(f.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (Exception e) { log("no layout"); }
            log("rail=" + side);
        }

        void release() {
            suspended = guard = true;
            pan = false;
            last = "Released toward " + side;
            log("release=" + side);
            invalidate();
            draw();
            handler.postDelayed(() -> {
                suspended = false;
                log("restore");
                invalidate();
            }, 3200);
        }
        int count;
        String last = "Ready";

        Lab(CarContext c) {
            super(c);
            c.getCarService(AppManager.class).setSurfaceCallback(this);
            getLifecycle().addObserver(new DefaultLifecycleObserver() {
                @Override public void onDestroy(LifecycleOwner owner) {
                    c.getCarService(AppManager.class).setSurfaceCallback(null);
                    handler.removeCallbacksAndMessages(null);
                    drop();
                }
            });
            log("session");
        }

        void log(String action) {
            Log.i("StepLab", action + " pan=" + pan + " selected=" + grid.selected());
        }
        void step(String src, int dx, int dy) {
            String before = grid.selected();
            grid.step(dx,dy);
            last = src + "     " + before + " → " + grid.selected();
            log("step=" + (++count) + " " + src + " " + before + "->" + grid.selected());
            draw();
        }
        @Override public Template onGetTemplate() {
            if (suspended) {
                Action inert = new Action.Builder().setIcon(new CarIcon.Builder(
                    IconCompat.createWithResource(getCarContext().getApplicationContext(), R.drawable.ic_back))
                    .build()).setEnabled(false).build();
                return new NavigationTemplate.Builder().setActionStrip(
                    new ActionStrip.Builder().addAction(inert).build()).build();
            }
            Action reset = new Action.Builder().setIcon(new CarIcon.Builder(
                IconCompat.createWithResource(getCarContext().getApplicationContext(),R.drawable.ic_back)).build())
                .setOnClickListener(() -> {
                    grid.focus.reset();
                    grid.focus.update(grid.frame,800,400,160,120,0,0);
                    log("reset");
                    last = "Reset";
                    draw();
                }).build();
            return new NavigationTemplate.Builder()
                .setActionStrip(new ActionStrip.Builder().addAction(reset).build())
                .setMapActionStrip(new ActionStrip.Builder().addAction(Action.PAN).build())
                .setPanModeListener(on -> {log("callback=" + on);
                    if (suspended || (guard && !on)) return;
                    if (on) { guard = false; readLayout(); }
                    pan = on; log("mode"); draw();}).build();
        }
        @Override public void onScroll(float dx,float dy) {
            if (guard && !suspended && (dx == 0) != (dy == 0)
                    && Math.max(Math.abs(dx),Math.abs(dy)) >= 30) {
                guard = false; pan = true; log("resume");
            }
            if (!pan || (dx == 0) == (dy == 0) || Math.max(Math.abs(dx),Math.abs(dy)) < 30) {
                log("ignored " + dx + "," + dy);
                return;
            }
            String command = dx < 0 ? "PREV" : dx > 0 ? "NEXT" : dy < 0 ? "UP" : "DOWN";
            int dir = dx < 0 ? 2 : dx > 0 ? 3 : dy < 0 ? 0 : 1;
            FocusTarget before = grid.focus.selected();
            step(command, (int) Math.signum(dx), (int) Math.signum(dy));
            if (dir == (side < 0 ? 1 : side) && before.sameBox(grid.focus.selected())
                    && grid.focus.canTap(grid.frame) && grid.frame.boxes.size() >= 2
                    && (dir >= 2 || FocusTarget.next(grid.frame.boxes, before.x(), before.y(), 0, dir == 1 ? 1 : -1) == null))
                release();
        }
        @Override public void onClick(float x,float y) { log(guard ? "ignore surface click" : "surface click"); }
        @Override public void onFling(float x,float y) { log("fling"); }
        @Override public void onScale(float x,float y,float f) { log("scale " + f); }
        void drop() {
            if (surface != null) surface.release();
            surface = null;
        }
        @Override public void onSurfaceAvailable(SurfaceContainer sc) {
            Surface next = sc.getSurface();
            if (surface != next) drop();
            surface = next;
            log("available " + sc.getWidth() + "x" + sc.getHeight());
            draw();
        }
        @Override public void onSurfaceDestroyed(SurfaceContainer sc) { drop(); log("destroyed"); }
        void draw() {
            if (surface == null || !surface.isValid()) return;
            try { render(); }
            catch (IllegalArgumentException | IllegalStateException | Surface.OutOfResourcesException ex) {
                log("surface unavailable, waiting for replacement " + ex.getClass().getSimpleName());
                drop();
            }
        }
        void render() {
            Canvas c = surface.lockCanvas(null);
            try {
                c.drawColor(0xff0d1826);
                c.scale(c.getWidth()/800f,c.getHeight()/400f);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(21);
                p.setColor(0xffb1cede);
                c.drawText(pan ? "PAN    /    RAIL " + side : "AnyAuto Rail",380,48,p);
                for (FocusTarget box : grid.visual) {
                    p.setColor(pan && grid.focus.selected() == box ? 0xff39e2ef : 0xff293f55);
                    c.drawRoundRect(box.left,box.top,box.right,box.bottom,15,15,p);
                    p.setColor(pan && grid.focus.selected() == box ? 0xff102132 : Color.WHITE);
                    p.setTextSize(34);
                    c.drawText(grid.label(box),box.x(),box.y()+12,p);
                }
                p.setColor(Color.WHITE);
                p.setTextSize(21);
                c.drawText("#" + count + "     " + last,380,356,p);
            } finally { surface.unlockCanvasAndPost(c); }
        }
    }
}
