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
import java.util.Arrays;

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
        final SmartFocus focus = new SmartFocus(false);
        final SmartFocus.Frame frame = new SmartFocus.Frame(1, Arrays.asList(
            new FocusTarget(95,155,275,250), new FocusTarget(310,155,490,250),
            new FocusTarget(525,155,705,250)));
        Surface surface;
        boolean pan;
        int count;
        String last = "Ready";

        Lab(CarContext c) {
            super(c);
            focus.update(frame,800,400,400,200,0,0);
            c.getCarService(AppManager.class).setSurfaceCallback(this);
            getLifecycle().addObserver(new DefaultLifecycleObserver() {
                @Override public void onDestroy(LifecycleOwner owner) {
                    c.getCarService(AppManager.class).setSurfaceCallback(null);
                    drop();
                }
            });
            log("session");
        }

        void log(String action) {
            Log.i(RotaryEvents.TAG, action + " pan=" + pan + " selected=" + frame.boxes.indexOf(focus.selected()));
        }
        void step(String src, int dx, int dy) {
            last = src;
            count++;
            if (dx != 0 || dy != 0) focus.update(frame,800,400,400,200,dx,dy);
            log(src + " count=" + count);
            draw();
        }
        Action key(int icon, String name, int dx) {
            return new Action.Builder().setIcon(new CarIcon.Builder(
                IconCompat.createWithResource(getCarContext().getApplicationContext(),icon)).build())
                .setOnClickListener(() -> step("native " + name,dx,0)).build();
        }
        @Override public Template onGetTemplate() {
            return new NavigationTemplate.Builder()
                .setActionStrip(new ActionStrip.Builder()
                    .addAction(key(R.drawable.ic_arrow_left,"prev",-1))
                    .addAction(key(R.drawable.ic_check,"confirm",0))
                    .addAction(key(R.drawable.ic_arrow_right,"next",1)).build())
                .setMapActionStrip(new ActionStrip.Builder().addAction(Action.PAN).build())
                .setPanModeListener(on -> {pan = on; log("mode"); draw();}).build();
        }
        @Override public void onScroll(float dx,float dy) {
            step("scroll " + dx + "," + dy, (int) Math.signum(dx),(int) Math.signum(dy));
        }
        @Override public void onClick(float x,float y) { step("surface click",0,0); }
        @Override public void onFling(float x,float y) { log("fling"); }
        @Override public void onScale(float x,float y,float f) { log("scale " + f); }
        void drop() {
            RotaryEvents.setProjection(false);
            if (surface != null) surface.release();
            surface = null;
        }
        @Override public void onSurfaceAvailable(SurfaceContainer sc) {
            Surface next = sc.getSurface();
            if (surface != next) drop();
            surface = next;
            RotaryEvents.setProjection(surface != null);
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
                c.drawText(pan ? "PAN" : "AnyAuto Rotary",400,119,p);
                int i = 0;
                for (FocusTarget box : frame.boxes) {
                    p.setColor(focus.selected() == box ? 0xff39e2ef : 0xff293f55);
                    c.drawRoundRect(box.left,box.top,box.right,box.bottom,15,15,p);
                    p.setColor(focus.selected() == box ? 0xff102132 : Color.WHITE);
                    p.setTextSize(34);
                    c.drawText(String.valueOf((char)('A'+i++)),box.x(),box.y()+12,p);
                }
                p.setColor(Color.WHITE);
                p.setTextSize(21);
                c.drawText(count + "  " + last,400,310,p);
            } finally { surface.unlockCanvasAndPost(c); }
        }
    }
}
