package com.mag.anyauto;

import android.content.*;
import android.graphics.*;
import android.util.Log;
import android.view.Surface;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.*;
import androidx.car.app.model.*;
import androidx.car.app.navigation.model.MapWithContentTemplate;
import androidx.car.app.navigation.model.MapController;
import androidx.car.app.validation.HostValidator;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

/** Emulator test only. No interaction with the user's map, keyboard or navigation. */
public final class ListCar extends CarAppService {
    private static final String TAG = "RotaryList";
    private static Lab live;
    private static final String[] modes = {"map", "list", "rows", "long", "routes", "home", "exit", "duration", "secondary"};
    public static final class Mode extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            int n = intent.getIntExtra("mode", -1);
            if (n < 0 || n >= modes.length) return;
            context.getSharedPreferences(TAG, 0).edit().putInt("mode", n).apply();
            if (live != null) {
                live.mode = n;
                live.selected = 0;
                live.calls = 0;
                live.invalidate();
                live.draw();
            }
        }
    }
    @Override public HostValidator createHostValidator() {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR;
    }
    @Override public Session onCreateSession(SessionInfo info) {
        return new Session() {
            @Override public Screen onCreateScreen(Intent intent) { return new Lab(getCarContext()); }
        };
    }
    static final class Lab extends Screen implements SurfaceCallback {
        int mode, selected, calls;
        Surface surface;
        final java.util.List<FocusTarget> home = new java.util.ArrayList<>();
        final java.util.List<FocusTarget> exit = java.util.Arrays.asList(
            new FocusTarget(8,313,184,392), new FocusTarget(184,313,360,392));
        final String[] names = {"搜索","回家","去公司","4","5","6","7","8","9","10"};
        final String[] buttons = {"退出导航","取消"};
        int limit;
        Lab(CarContext c) {
            super(c);
            live = this;
            mode = c.getSharedPreferences(TAG, 0).getInt("mode", 0);
            limit = c.getCarService(ConstraintManager.class).getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_ROUTE_LIST);
            event("host route limit=" + limit);
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(c.getAssets().open("home.csv")))) {
                r.readLine();
                String line;
                while ((line = r.readLine()) != null) {
                    String[] f = line.split(",");
                    home.add(new FocusTarget(Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                            Integer.parseInt(f[3]), Integer.parseInt(f[4])));
                }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            c.getCarService(AppManager.class).setSurfaceCallback(this);
            getLifecycle().addObserver(new DefaultLifecycleObserver() {
                @Override public void onDestroy(LifecycleOwner owner) {
                    if (live == Lab.this) {
                        live = null;
                        c.getCarService(AppManager.class).setSurfaceCallback(null);
                    }
                    release();
                }
            });
            event("session api=" + c.getCarAppApiLevel());
        }
        void event(String msg) { Log.i(TAG, modes[mode] + " " + msg); }
        boolean replay() { return mode == 5 || mode == 6; }
        String title(int i) { return mode == 5 ? names[i] : mode == 6 ? buttons[i] : "Target " + (char)('A'+i); }
        java.util.List<FocusTarget> boxes() { return mode == 5 ? home : exit; }
        void select(String type, int i) {
            if (replay()) {
                if (i < 0 || i >= boxes().size()) return;
                FocusTarget target = boxes().get(i);
                int dx = i - selected;
                if (Math.abs(dx)==1 && !StepOrder.adjacent(boxes(),boxes().get(selected),dx,400).sameBox(target))
                    event("step mismatch");
                event("preview " + title(i) + " center=" + target.x() + "," + target.y() + " delta=" + dx);
            }
            selected = i;
            calls++;
            event(type + " index=" + i + " calls=" + calls);
            draw();
        }
        @Override public Template onGetTemplate() {
            event("template selected=" + selected);
            ItemList.Builder items = new ItemList.Builder();
            int count = mode == 3 ? 10 : 3;
            if (replay()) count = Math.min(limit,boxes().size());
            for (int i = 0; i < count; i++) {
                final int n = i;
                Row.Builder row = new Row.Builder().setTitle(title(i));
                if (mode == 8) {
                    CarIcon icon = new CarIcon.Builder(androidx.core.graphics.drawable.IconCompat
                            .createWithResource(getCarContext(),R.drawable.ic_check)).build();
                    row.addAction(new Action.Builder().setIcon(icon)
                            .setOnClickListener(() -> event("secondary action " + n)).build());
                }
                if (mode == 2) row.setOnClickListener(() -> select("rowClick", n));
                if (mode >= 4) {
                    android.text.SpannableString eta = new android.text.SpannableString("  drive");
                    eta.setSpan(DurationSpan.create(300 + 60 * i), 0, 1, 0);
                    row.addText(eta);
                }
                items.addItem(row.build());
            }
            if (mode != 2) items.setSelectedIndex(selected).setOnSelectedListener(i -> select("onSelected", i));
            items.setOnItemsVisibilityChangedListener((a,b) -> event("visible=" + a + ".." + b));
            ItemList model = items.build();
            if (mode >= 4 && mode <= 6) {
                return new androidx.car.app.navigation.model.RoutePreviewNavigationTemplate.Builder()
                    .setTitle("Preview test").setHeaderAction(Action.APP_ICON).setItemList(model)
                    .setNavigateAction(new Action.Builder().setTitle("Test")
                        .setOnClickListener(() -> event("mock action " + title(selected))).build()).build();
            }
            ListTemplate.Builder list = new ListTemplate.Builder().setSingleList(model);
            if (mode == 1) return list.setHeaderAction(Action.APP_ICON).setTitle("Selection test").build();
            return new MapWithContentTemplate.Builder()
                .setMapController(new MapController.Builder().setMapActionStrip(
                        new ActionStrip.Builder().addAction(Action.PAN).build())
                    .setPanModeListener(on -> event("pan=" + on)).build())
                .setContentTemplate(list.build()).build();
        }
        @Override public void onScroll(float x,float y) { event("scroll=" + x + "," + y); }
        @Override public void onClick(float x,float y) { event("surface click"); }
        @Override public void onScale(float x,float y,float f) { event("scale=" + f); }
        @Override public void onFling(float x,float y) { event("fling"); }
        @Override public void onSurfaceAvailable(SurfaceContainer sc) {
            if (surface != sc.getSurface()) release();
            surface = sc.getSurface();
            event("surface");
            draw();
        }
        @Override public void onSurfaceDestroyed(SurfaceContainer sc) { release(); }
        void release() { if (surface != null) surface.release(); surface = null; }
        void draw() {
            if (surface == null || !surface.isValid()) return;
            try {
                Canvas canvas = surface.lockCanvas(null);
                try {
                    canvas.drawColor(0xff102239);
                    canvas.scale(canvas.getWidth()/800f, canvas.getHeight()/400f);
                    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setColor(0xfffcfcfc);
                    p.setTextSize(22);
                    canvas.drawText(modes[mode]+"    events: "+calls, 574, 70, p);
                    if (replay()) {
                        canvas.drawText("X9U replay    " + title(selected), 574, 116, p);
                        canvas.translate(408,153);
                        canvas.scale(.47f,.47f);
                        p.setColor(0xff243d5f);
                        canvas.drawRect(0,0,800,400,p);
                        p.setTextSize(30);
                        for (int i=0;i<boxes().size();i++) {
                            FocusTarget box=boxes().get(i);
                            p.setColor(i==selected?0xff33e4ef:0xff4a6585);
                            canvas.drawRect(box.left+1,box.top+1,box.right-1,box.bottom-1,p);
                            p.setColor(i==selected?0xff112437:Color.WHITE);
                            canvas.drawText(title(i),box.x(),box.y()+10,p);
                        }
                        return;
                    }
                    int first = (selected / 3) * 3;
                    for (int i = first; i < Math.min(first+3, mode==3?10:3); i++) {
                        int y = 96 + (i-first)*82;
                        p.setColor(i==selected?0xff33e4ef:0xff243d5f);
                        canvas.drawRoundRect(460,y,688,y+68,12,12,p);
                        p.setColor(i==selected?0xff112437:Color.WHITE);
                        canvas.drawText("Target " + (char)('A'+i),574,y+41,p);
                    }
                } finally { surface.unlockCanvasAndPost(canvas); }
            } catch (RuntimeException e) { event("draw failure "+e.getClass().getSimpleName()); }
        }
    }
}
