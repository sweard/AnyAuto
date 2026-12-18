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
    private static final String TAG = "RotorReset";
    private static Lab live;
    private static final String[] modes = {"base","reset","eta","compact","load","pan","full","manual","label","delay","disable","rebuild","shorten","compact2","compact1","narrow","auto"};
    public static final class Mode extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            int n=intent.getIntExtra("mode",-1);
            if (n>=10 && n<=14) return; // Not safe on a scrolling host.
            if (n<0 || n>=modes.length) return;
            context.getSharedPreferences(TAG,0).edit().putInt("mode",n).apply();
            if (live!=null) live.change(n,intent.getIntExtra("index",1));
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
        int mode, calls, generation, epoch, changes, target = 4, wanted = 1, last = -1;
        boolean loading, restoring;
        final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        final String[] labels = {"Prev","Current","Next"};
        Surface surface;
        final java.util.List<FocusTarget> home = new java.util.ArrayList<>();
        final String[] names = {"搜索","回家","去公司","4","5","6","7","8","9","10"};

        int limit;
        Lab(CarContext c) {
            super(c);
            live = this;
            mode = c.getSharedPreferences(TAG, 0).getInt("mode", 16);
            if(mode>=10 && mode<=14) mode=16;
            restoring=mode==16;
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
        void change(int n, int index) {
            epoch++;
            mode=n;
            wanted=index;
            last=-1;
            loading=false;
            restoring=mode==16;
            changes=calls=0;
            target=4;
            event("start index="+wanted);
            invalidate();
            draw();
        }
        void select(int e, int g, int i) {
            event("selected="+i+" gen="+g+" previous="+last+" requested="+wanted);
            if(e!=epoch || g!=generation || loading) return;
            if (mode==16 && restoring && changes==0) {
                last=i;
                if (i==1) main.postDelayed(()->{
                    if (live!=this || e!=epoch || g!=generation || !restoring || last!=1) return;
                    event("initial center confirmed");
                    restoring=false;
                    invalidate();
                },230);
                return;
            }
            if (i==last) return;
            int was=last;
            last=i;
            if (restoring || (mode==13||mode==14)) return;
            if(was<0 || mode==7 || (i==1 && mode!=0 && mode!=5)) return;
            int direction=Integer.signum(i-was);
            FocusTarget next=StepOrder.adjacent(home,home.get(target),direction,400);
            target=home.indexOf(next);
            calls++;
            event("step="+calls+" target="+target+" center="+next.x()+","+next.y());
            draw();
            if(mode==0 || mode==5 || i==1 || (mode<15 && changes>=14)) return;
            changes++;
            main.postDelayed(()->{
                if(e!=epoch || live!=this) return;
                event("request center after="+i+" round="+changes);
                loading=mode==4 || mode==11;
                restoring=mode>=10;
                invalidate();
            },mode>=15?350:mode==9?400:80);
        }
        @Override public Template onGetTemplate() {
            int g=++generation, e=epoch;
            event("template gen="+g+" index="+wanted+" loading="+loading);
            Action test = new Action.Builder().setTitle("Test")
                    .setOnClickListener(()->event("mock press at="+target)).build();
            if(mode==6) return new androidx.car.app.navigation.model.NavigationTemplate.Builder()
                .setActionStrip(new ActionStrip.Builder().addAction(test).build()).build();
            androidx.car.app.navigation.model.RoutePreviewNavigationTemplate.Builder b =
                new androidx.car.app.navigation.model.RoutePreviewNavigationTemplate.Builder();
            if(mode!=3 && mode!=5) b.setTitle("Preview test").setHeaderAction(Action.APP_ICON);
            if(mode==5) b.setMapActionStrip(new ActionStrip.Builder().addAction(Action.PAN).build())
                         .setPanModeListener(on->event("pan="+on));
            if(loading) {
                main.postDelayed(()->{
                    if(e==epoch && live==this) {loading=false; invalidate();}
                },280);
                return b.setLoading(true).build();
            }
            ItemList.Builder items=new ItemList.Builder();
            boolean activeReset=restoring;
            int count=mode==14?1:(mode==13 || (mode==12 && restoring))?2:3;
            for(int i=0;i<count;i++) {
                String name=labels[i]+(mode==8?" "+changes:"");
                boolean small=mode==3 || mode==5 || mode>=13;
                android.text.SpannableString eta = new android.text.SpannableString(small?"  "+name:"  drive");
                eta.setSpan(DurationSpan.create(300+60*i+(mode==2?60*(changes%2):0)),0,1,0);
                Row.Builder row = new Row.Builder().setTitle(small?eta:name);
                if (restoring && mode!=12 && i!=1) row.setEnabled(false);
                if(!small) row.addText(eta);
                items.addItem(row.build());
            }
            if (activeReset && !(mode==16 && changes==0)) main.postDelayed(()->{
                if (live!=this || e!=epoch || g!=generation) return;
                event("restore all; observed="+last);
                restoring=false;
                invalidate();
            },mode>=15?230:380);
            if (mode>=13) b=new androidx.car.app.navigation.model.RoutePreviewNavigationTemplate.Builder();
            items.setSelectedIndex(Math.min(count-1,wanted)).setOnSelectedListener(i->select(e,g,i));
            items.setOnItemsVisibilityChangedListener((a,z)->event("visible="+a+".."+z+" gen="+g));
            return b.setItemList(items.build()).setNavigateAction(test).build();
        }
        @Override public void onVisibleAreaChanged(Rect r){ event("area="+r.toShortString()); }
        @Override public void onStableAreaChanged(Rect r){ event("stable="+r.toShortString()); }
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
                    canvas.drawText("X9U replay   #" + (target+1) + "   "+names[target],574,118,p);
                    canvas.translate(408,153);
                    canvas.scale(.47f,.47f);
                    p.setColor(0xff243d5f);
                    canvas.drawRect(0,0,800,400,p);
                    p.setTextSize(30);
                    for(int i=0;i<home.size();i++) {
                        FocusTarget box=home.get(i);
                        p.setColor(i==target?0xff33e4ef:0xff4a6585);
                        canvas.drawRect(box.left+1,box.top+1,box.right-1,box.bottom-1,p);
                        p.setColor(i==target?0xff112437:Color.WHITE);
                        canvas.drawText(names[i],box.x(),box.y()+10,p);
                    }
                } finally { surface.unlockCanvasAndPost(canvas); }
            } catch (RuntimeException e) { event("draw failure "+e.getClass().getSimpleName()); }
        }
    }
}
