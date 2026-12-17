package com.mag.anyauto;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Home: status cards only when something needs doing (the car
 * has the display, Shizuku isn't ready, not installed for the car), then the apps in the car with
 * Try, and one pinned button at the bottom, Choose apps. Help and the install guidance are in
 * the overflow menu.
 */
public final class MainActivity extends Activity implements Shell.Listener {
    static final String UNKNOWNAUTO = "com.mag.unknownauto";
    static final String UNKNOWNAUTO_RELEASES = "https://github.com/GitMag/UnknownAuto/releases/latest";
    private static final int MENU_HELP = 1, MENU_INSTALL = 2, MENU_KEYBOARD = 3, MENU_FULL = 4, MENU_PHONE_ON = 5,
            MENU_AUTO_UPDATE = 6, MENU_CHECK_UPDATE = 7, MENU_NAV_SIDE = 8, MENU_POINTER = 9, MENU_STRETCH = 10,
            MENU_RESOLUTION = 11, MENU_FOCUS = 12;

    private LinearLayout cards;
    private TextView section, sectionCount;
    private View empty;
    private final AppAdapter adapter = new AppAdapter();
    private List<Apps.App> chosen = new ArrayList<>();
    private final Runnable carChanged = this::refresh;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Shell.init(this);
        setTitle(R.string.app_name);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.VERTICAL);
        header.addView(cards);

        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(LinearLayout.HORIZONTAL);
        sec.setPadding(dp(16), dp(16), dp(16), dp(4));
        section = Ui.text(this, "In the car", 14, true, Ui.accent(this));
        sec.addView(section, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        sectionCount = Ui.text(this, "", 14, false, Ui.text2(this));
        sec.addView(sectionCount);
        header.addView(sec);

        empty = emptyState();
        header.addView(empty);

        ListView list = new ListView(this);
        list.addHeaderView(header, null, false);
        list.setAdapter(adapter);
        list.setDivider(null);
        list.setClipToPadding(false);
        list.setOnItemClickListener((parent, view, pos, id) -> {
            Apps.App a = (Apps.App) parent.getItemAtPosition(pos);
            if (a != null) tryApp(a);
        });

        Button choose = Ui.filled(this, "Choose apps");
        choose.setOnClickListener(v -> startActivity(new Intent(this, PickerActivity.class)));

        FrameLayout root = new FrameLayout(this);
        root.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48), Gravity.BOTTOM);
        root.addView(choose, bp);
        // the button sits 12 dp above the navigation bar; the list can scroll its last row clear of it
        // edge-to-edge (Android 15+): the top inset covers the status bar and the action bar
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars());
                top = i.top;
                bottom = i.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            bp.setMargins(dp(16), 0, dp(16), bottom + dp(12));
            choose.setLayoutParams(bp);
            list.setPadding(0, top, 0, bottom + dp(12 + 48 + 12));
            return insets;
        });
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Shell.addListener(this);
        Mirror.addCarListener(carChanged);
        Shell.connect();
        FocusRecovery.check(this);
        new Thread(() -> {
            List<Apps.App> apps = Apps.chosen(this);
            runOnUiThread(() -> {
                chosen = apps;
                refresh();
            });
        }, "anyauto-apps").start();
        refresh();
        // only here, while AnyAuto is open; skipped when turned off or checked within the hour
        Updater.check(this, false, r -> refresh());
    }

    @Override
    protected void onPause() {
        Shell.removeListener(this);
        Mirror.removeCarListener(carChanged);
        super.onPause();
    }

    @Override
    public void onShellChanged() {
        refresh();
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem focus = menu.findItem(MENU_FOCUS);
        if (focus != null) focus.setTitle("智能焦点 · " + Prefs.focus(this, null).label);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, MENU_FULL, 0, "Full screen in the car").setCheckable(true)
                .setChecked(Prefs.fullScreen(this));
        // Android 15+ only (Stretch): older Android keeps such apps upright
        if (Stretch.available()) {
            menu.add(0, MENU_STRETCH, 0, "Stretch portrait apps").setCheckable(true)
                    .setChecked(Prefs.stretchPortrait(this));
        }
        menu.add(0, MENU_PHONE_ON, 1, "手机屏幕管理 (Phone screen)");
        menu.add(0, MENU_KEYBOARD, 2, "Keyboard");
        menu.add(0, MENU_NAV_SIDE, 3, "Navigation bar side");
        menu.add(0, MENU_RESOLUTION, 3, "Display resolution");
        menu.add(0, MENU_POINTER, 3, "Pointer buttons (knob)").setCheckable(true)
                .setChecked(Prefs.pointerButtons(this));
        if (Build.VERSION.SDK_INT >= 30) {
            menu.add(0, MENU_FOCUS, 3, "智能焦点");
        }
        menu.add(0, MENU_AUTO_UPDATE, 4, "Check for updates automatically").setCheckable(true)
                .setChecked(Prefs.autoUpdate(this));
        menu.add(0, MENU_CHECK_UPDATE, 5, "Check for updates now");
        menu.add(0, MENU_HELP, 6, "Help");
        menu.add(0, MENU_INSTALL, 7, "Install for the car");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_FULL) {
            boolean on = !item.isChecked();
            item.setChecked(on);
            Prefs.setFullScreen(this, on);
            Mirror.settingsChanged();
            return true;
        }
        if (item.getItemId() == MENU_STRETCH) {
            boolean on = !item.isChecked();
            item.setChecked(on);
            Prefs.setStretchPortrait(this, on);
            Mirror.settingsChanged();
            Stretch.syncLater(this);
            return true;
        }
        if (item.getItemId() == MENU_PHONE_ON) {
            String[] modes = {"默认黑屏", "保持亮屏", "智能模式（实验性）"};
            new AlertDialog.Builder(this)
                    .setTitle("手机屏幕管理")
                    .setSingleChoiceItems(modes, Prefs.screenMode(this), (d, mode) -> {
                        d.dismiss();
                        if (mode != Prefs.SCREEN_SMART) {
                            Prefs.setScreenMode(this, mode);
                            Mirror.settingsChanged();
                            refresh();
                            return;
                        }
                        new AlertDialog.Builder(this)
                                .setTitle("智能模式")
                                .setMessage("解锁时可正常使用手机。安全锁屏后，AnyAuto 会尝试恢复车机画面并关闭手机屏幕，期间可能短暂亮屏或停顿。"
                                        + "\n\n黑屏时按一次电源键，等锁屏界面出现后正常解锁。需设置安全锁屏。"
                                        + "\n\n键盘位置保持不变。使用手机键盘时，请先解锁手机，再在车机上选择输入框。")
                                .setPositiveButton("启用", (dialog, button) -> {
                                    Prefs.setScreenMode(this, Prefs.SCREEN_SMART);
                                    Mirror.settingsChanged();
                                    refresh();
                                })
                                .setNegativeButton("取消", null).show();
                    })
                    .setNegativeButton("取消", null).show();
            return true;
        }
        if (item.getItemId() == MENU_FOCUS) {
            showFocusMode(null);
            return true;
        }
        if (item.getItemId() == MENU_POINTER) {
            boolean on = !item.isChecked();
            item.setChecked(on);
            Prefs.setPointerButtons(this, on);
            Mirror.settingsChanged();
            if (on) {
                new AlertDialog.Builder(this)
                        .setTitle("Pointer buttons")
                        .setMessage("For cars with a knob where Android Auto shows no pan button (✥). "
                                + "Android Auto's buttons on the car screen get Pointer: press it, then use the arrows "
                                + "to move the ring and Tap to click there. Done brings the usual buttons back.")
                        .setPositiveButton("OK", null)
                        .show();
            }
            return true;
        }
        if (item.getItemId() == MENU_AUTO_UPDATE) {
            boolean on = !item.isChecked();
            item.setChecked(on);
            Prefs.setAutoUpdate(this, on);
            return true;
        }
        if (item.getItemId() == MENU_CHECK_UPDATE) {
            android.widget.Toast.makeText(this, "Checking for updates…", android.widget.Toast.LENGTH_SHORT).show();
            Updater.check(this, true, r -> {
                String m = r.error != null ? "Couldn't check for updates: " + r.error
                        : r.version != null ? "AnyAuto " + r.version + " is ready to install"
                        : "AnyAuto is up to date";
                android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_LONG).show();
                refresh();
            });
            return true;
        }
        if (item.getItemId() == MENU_KEYBOARD) {
            String[] choices = {"On the car screen（车机键盘）", "On the phone（手机键盘）"};
            new AlertDialog.Builder(this)
                    .setTitle("键盘位置")
                    .setSingleChoiceItems(choices, Prefs.keyboardOnCar(this) ? 0 : 1, (d, which) -> {
                        Prefs.setKeyboardOnCar(this, which == 0);
                        Mirror.settingsChanged();
                        refresh();
                        d.dismiss();
                    })
                    .setNegativeButton("Close", null)
                    .show();
            return true;
        }
        if (item.getItemId() == MENU_NAV_SIDE) {
            String[] choices = {"Left", "Right"};
            new AlertDialog.Builder(this)
                    .setTitle("Navigation bar on the car screen")
                    .setSingleChoiceItems(choices, Prefs.navRight(this) ? 1 : 0, (d, which) -> {
                        Prefs.setNavRight(this, which == 1);
                        Mirror.settingsChanged();
                        d.dismiss();
                    })
                    .setNegativeButton("Close", null)
                    .show();
            return true;
        }
        if (item.getItemId() == MENU_RESOLUTION) {
            int[] heights = {0, 360, 480, 720, 1080, 1440};
            String[] choices = {
                    "Car native (default)",
                    "360p",
                    "480p",
                    "720p",
                    "1080p",
                    "1440p (2K)"
            };
            int current = Prefs.virtualHeight(this);
            int checked = 0;
            for (int i = 0; i < heights.length; i++) {
                if (heights[i] == current) {
                    checked = i;
                    break;
                }
            }
            new AlertDialog.Builder(this)
                    .setTitle("Display resolution")
                    .setSingleChoiceItems(choices, checked, (d, which) -> {
                        Prefs.setVirtualHeight(this, heights[which]);
                        Mirror.settingsChanged();
                        d.dismiss();
                    })
                    .setNegativeButton("Close", null)
                    .show();
            return true;
        }
        if (item.getItemId() == MENU_HELP) {
            startActivity(new Intent(this, HelpActivity.class));
            return true;
        }
        if (item.getItemId() == MENU_INSTALL) {
            new AlertDialog.Builder(this)
                    .setTitle(installedForCar(this) ? "Installed for the car" : "Not installed for the car")
                    .setMessage(installedForCar(this)
                            ? "AnyAuto was installed in a way Android Auto accepts. After an update, install it with UnknownAuto again."
                            : INSTALL_BODY)
                    .setPositiveButton(unknownAutoLabel(this), (d, w) -> openUnknownAuto(this))
                    .setNegativeButton("Close", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private static final String INSTALL_BODY = "Android Auto only runs apps installed from Google Play. "
            + "Reinstall AnyAuto with UnknownAuto before using it in a car. The desktop head unit works either way.";

    // ------------------------------------------------------------------ status cards

    private void refresh() {
        cards.removeAllViews();
        boolean onCar = Mirror.carShowing();
        if (onCar) {
            cards.addView(card(R.drawable.ic_car, "On the car screen",
                    Prefs.phoneGroup(this) == 0 || Prefs.screenMode(this) != Prefs.SCREEN_DARK || !Prefs.keyboardOnCar(this)
                            ? "The car is using the display. Try is unavailable meanwhile."
                            : "The car is using the display. The phone stays awake with its screen off. Try is unavailable meanwhile."));
        }
        Shell.State st = Shell.state();
        // "Shizuku", or the fork the phone has instead ("Shevery")
        String shizuku = Shell.managerLabel();
        switch (st) {
            case READY:
                if (Shell.rootOnOldAndroid()) {
                    cards.addView(card(R.drawable.ic_shell, shizuku + " runs as root",
                            "On Android 13 and older, Android won't give root the car display. In " + shizuku + ", start it with Wireless debugging instead.",
                            Ui.filled(this, "Open " + shizuku), v -> openShizuku()));
                    break;
                }
                cards.addView(slim(Ui.icon(this, R.drawable.ic_check, Ui.accent(this)), null, shizuku + " is running"));
                break;
            case CONNECTING:
                ProgressBar p = new ProgressBar(this);
                p.setIndeterminate(true);
                cards.addView(slim(null, p, "Connecting to " + shizuku + "…"));
                break;
            case NO_SHIZUKU:
                cards.addView(card(R.drawable.ic_shell, "Shizuku isn't installed",
                        "AnyAuto needs Shizuku or a Shizuku fork. It gives the app the rights adb has, without root.",
                        Ui.filled(this, "Get Shizuku"), v -> openStore()));
                break;
            case NOT_RUNNING:
                cards.addView(card(R.drawable.ic_shell, shizuku + " isn't running",
                        "Start it in " + shizuku + ": Wireless debugging, then Start. It stops at every reboot.",
                        Ui.filled(this, "Open " + shizuku), v -> openShizuku()));
                break;
            case OLD_SHIZUKU:
                cards.addView(card(R.drawable.ic_shell, "Shizuku is too old",
                        "Update Shizuku to version 11 or newer.",
                        Ui.filled(this, "Update Shizuku"), v -> openStore()));
                break;
            case NO_PERMISSION:
                cards.addView(card(R.drawable.ic_shell, "Allow AnyAuto in " + shizuku,
                        shizuku + " asks once. Choose Allow all the time.",
                        Ui.filled(this, "Allow"), v -> Shell.requestPermission()));
                break;
        }
        String update = Updater.readyVersion(this);
        if (update != null) {
            boolean ua = isUnknownAutoInstalled(this);
            View c = card(R.drawable.ic_check, "AnyAuto " + update + " is ready",
                    ua ? "Tap Update, then Install in UnknownAuto. UnknownAuto keeps AnyAuto installed the way Android Auto accepts."
                            : "Updates install with UnknownAuto, so Android Auto keeps accepting AnyAuto. Get UnknownAuto first.",
                    Ui.filled(this, ua ? "Update" : "Get UnknownAuto"),
                    v -> {
                        if (ua) Updater.install(this);
                        else openUnknownAuto(this);
                    });
            Button news = Ui.textButton(this, "What's new");
            news.setOnClickListener(v -> Updater.openReleasePage(this));
            ((LinearLayout) c.findViewWithTag("buttons")).addView(news, 0);
            cards.addView(c);
        }
        long version = versionCode();
        if (!installedForCar(this) && !Prefs.installCardHidden(this, version)) {
            View c = card(R.drawable.ic_car, "Not installed for the car", INSTALL_BODY,
                    Ui.filled(this, unknownAutoLabel(this)), v -> openUnknownAuto(this));
            Button hide = Ui.textButton(this, "Hide");
            hide.setOnClickListener(v -> {
                Prefs.hideInstallCard(this, version);
                refresh();
            });
            LinearLayout buttons = c.findViewWithTag("buttons");
            buttons.addView(hide, 0);
            cards.addView(c);
        }

        // before the first drives: a black phone is on purpose, not a crash
        int group = Prefs.phoneGroup(this);
        if (!onCar && group != 0 && Prefs.screenMode(this) == Prefs.SCREEN_DARK
                && Prefs.keyboardOnCar(this) && !Prefs.darkNoteHidden(this)) {
            View c = card(R.drawable.ic_phone_sleep,
                    group == 1 ? "The phone's screen goes dark in the car" : "The phone's screen may go dark in the car",
                    (group == 1 ? "On this phone, the car screen only runs while the phone is awake. So while"
                            : "On some phones, the car screen only runs while the phone is awake. On those, while")
                            + " the car shows AnyAuto, the phone stays awake with its screen off. That's on purpose, "
                            + "not a crash: the screen comes back when you leave AnyAuto in the car. "
                            + "To keep it on, choose ⋮ → 手机屏幕管理 → 保持亮屏.",
                    Ui.textButton(this, "Got it"), v -> {
                        Prefs.hideDarkNote(this);
                        refresh();
                    });
            cards.addView(c);
        }

        boolean none = chosen.isEmpty();
        section.setVisibility(none ? View.GONE : View.VISIBLE);
        sectionCount.setVisibility(none ? View.GONE : View.VISIBLE);
        sectionCount.setText(chosen.size() == 1 ? "1 app" : chosen.size() + " apps");
        empty.setVisibility(none ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private View card(int icon, String title, String body) {
        return card(icon, title, body, null, null);
    }

    /** A card: icon + title, body, buttons right-aligned (the fixing one filled). */
    private View card(int icon, String title, String body, Button button, View.OnClickListener action) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(16), dp(16), dp(button != null ? 8 : 16));
        c.setBackground(Ui.round(Ui.card(this), dp(16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(16), dp(12), dp(16), 0);
        c.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Ui.icon(this, icon, Ui.text(this)));
        top.addView(iv, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView t = Ui.text(this, title, 16, true, Ui.text(this));
        t.setPadding(dp(12), 0, 0, 0);
        top.addView(t);
        c.addView(top);
        TextView bt = Ui.text(this, body, 14, false, Ui.text2(this));
        bt.setPadding(0, dp(8), 0, 0);
        c.addView(bt);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setTag("buttons");
        buttons.setGravity(Gravity.END);
        if (button != null) {
            button.setOnClickListener(action);
            buttons.addView(button);
            buttons.setPadding(0, dp(8), 0, 0);
            c.addView(buttons);
        }
        return c;
    }

    /** A slim status row without a card: ready, connecting. */
    private View slim(android.graphics.drawable.Drawable icon, View leading, String text) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(16), dp(8), dp(16), 0);
        r.setMinimumHeight(dp(40));
        if (leading != null) {
            r.addView(leading, new LinearLayout.LayoutParams(dp(20), dp(20)));
        } else {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(icon);
            r.addView(iv, new LinearLayout.LayoutParams(dp(20), dp(20)));
        }
        TextView t = Ui.text(this, text, 14, false, Ui.text2(this));
        t.setPadding(dp(12), 0, 0, 0);
        r.addView(t);
        return r;
    }

    private View emptyState() {
        LinearLayout e = new LinearLayout(this);
        e.setOrientation(LinearLayout.VERTICAL);
        e.setGravity(Gravity.CENTER_HORIZONTAL);
        e.setPadding(dp(32), dp(72), dp(32), dp(24));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Ui.icon(this, R.drawable.ic_car, Ui.text2(this)));
        e.addView(iv, new LinearLayout.LayoutParams(dp(64), dp(64)));
        TextView t = Ui.text(this, "No apps in the car yet", 18, true, Ui.text(this));
        t.setPadding(0, dp(16), 0, dp(8));
        t.setGravity(Gravity.CENTER);
        e.addView(t);
        TextView b = Ui.text(this, "Choose the phone apps to show on the car screen.", 14, false, Ui.text2(this));
        b.setGravity(Gravity.CENTER);
        e.addView(b);
        return e;
    }

    // ------------------------------------------------------------------ actions

    private void showFocusMode(Apps.App app) {
        String pkg = app == null ? null : app.component.getPackageName();
        FocusMode global = Prefs.focus(this, null);
        FocusMode selected = app == null ? global : Prefs.appFocus(this, pkg);
        int offset = app == null ? 0 : 1;
        String[] options = new String[FocusMode.values().length + offset];
        if (app != null) options[0] = "跟随全局（" + global.label + "）";
        options[offset + FocusMode.AUTO.ordinal()] = "自动（优先焦点，无控件时用鼠标）";
        options[offset + FocusMode.SMART.ordinal()] = "智能焦点（仅青色框）";
        options[offset + FocusMode.FREE.ordinal()] = "自由鼠标（仅白色圆环）";
        boolean connected = AmapFocusService.current() != null;
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle((app == null ? "全局" : app.label) + " · 智能焦点"
                        + (connected ? "" : "\n无障碍服务未连接"))
                .setSingleChoiceItems(options, selected == null ? 0 : selected.ordinal() + offset, (d, which) -> {
                    Prefs.setFocus(this, pkg, which < offset ? null : FocusMode.values()[which - offset]);
                    d.dismiss();
                    adapter.notifyDataSetChanged();
                    invalidateOptionsMenu();
                    Mirror.settingsChanged();
                    FocusRecovery.check(this);
                    if (Prefs.focus(this, pkg) != FocusMode.FREE && AmapFocusService.current() == null)
                        explainFocusService();
                })
                .setNegativeButton("取消", null);
        if (!connected) dialog.setNeutralButton("启用无障碍服务", (d, w) -> explainFocusService());
        else if (app == null) dialog.setNeutralButton("关闭无障碍服务", (d, w) -> {
            AmapFocusService service = AmapFocusService.current();
            if (service != null) service.disableSelf();
        });
        dialog.show();
    }

    private void explainFocusService() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.amap_focus_title)
                .setMessage(getString(R.string.amap_focus_description)
                        + "\n\n请在系统设置中手动开启「" + getString(R.string.amap_focus_title)
                        + "」。未连接时，自动模式使用自由鼠标，智能焦点模式无法选择控件。")
                .setPositiveButton("前往设置", (d, w) ->
                        startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("暂不开启", null).show();
    }

    private void tryApp(Apps.App a) {
        if (Mirror.carShowing()) return;
        startActivity(new Intent(this, PreviewActivity.class).putExtra(PreviewActivity.EXTRA_APP, a.component));
    }

    private void openStore() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + Shell.SHIZUKU_PACKAGE)));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")));
        }
    }

    private void openShizuku() {
        String pkg = Shell.manager();
        Intent i = pkg == null ? null : getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
        else openStore();
    }

    static boolean isUnknownAutoInstalled(Context c) {
        return c.getPackageManager().getLaunchIntentForPackage(UNKNOWNAUTO) != null;
    }

    static String unknownAutoLabel(Context c) {
        return c.getPackageManager().getLaunchIntentForPackage(UNKNOWNAUTO) != null ? "Open UnknownAuto" : "Get UnknownAuto";
    }

    static void openUnknownAuto(Context c) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(UNKNOWNAUTO);
        if (i == null) i = new Intent(Intent.ACTION_VIEW, Uri.parse(UNKNOWNAUTO_RELEASES));
        c.startActivity(i);
    }

    /** Installed as if from Google Play (UnknownAuto): the only install Android Auto runs in a car. */
    static boolean installedForCar(Context c) {
        try {
            PackageManager pm = c.getPackageManager();
            String installer = Build.VERSION.SDK_INT >= 30
                    ? pm.getInstallSourceInfo(c.getPackageName()).getInstallingPackageName()
                    : pm.getInstallerPackageName(c.getPackageName());
            return "com.android.vending".equals(installer);
        } catch (Exception e) {
            return false;
        }
    }

    private long versionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ chosen apps

    private final class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return chosen.size();
        }

        @Override
        public Apps.App getItem(int i) {
            return chosen.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public boolean isEnabled(int i) {
            return !Mirror.carShowing();
        }

        @Override
        public View getView(int i, View v, ViewGroup parent) {
            Row r;
            if (v == null) {
                r = new Row();
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(8), dp(8), dp(8));
                r.icon = new ImageView(MainActivity.this);
                row.addView(r.icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
                r.label = Ui.text(MainActivity.this, "", 16, false, Ui.text(MainActivity.this));
                r.label.setPadding(dp(16), 0, dp(8), 0);
                row.addView(r.label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                if (Build.VERSION.SDK_INT >= 30) {
                    r.focus = Ui.textButton(MainActivity.this, "");
                    r.focus.setFocusable(false);
                    r.focus.setPadding(dp(8), 0, dp(8), 0);
                    row.addView(r.focus);
                }
                // Tapping the rest of the row opens Try.
                r.tryIt = Ui.textButton(MainActivity.this, "Try");
                r.tryIt.setMinWidth(dp(48));
                r.tryIt.setMinimumWidth(dp(48));
                r.tryIt.setPadding(dp(8), 0, dp(8), 0);
                r.tryIt.setClickable(false);
                r.tryIt.setFocusable(false);
                row.addView(r.tryIt);
                row.setTag(r);
                v = row;
            } else {
                r = (Row) v.getTag();
            }
            Apps.App a = chosen.get(i);
            r.icon.setImageDrawable(a.icon(getPackageManager()));
            r.label.setText(a.label);
            if (r.focus != null) {
                FocusMode mode = Prefs.appFocus(MainActivity.this, a.component.getPackageName());
                String label = mode == null ? "跟随 · " + Prefs.focus(MainActivity.this, null).label : mode.label;
                r.focus.setText(label + " ▾");
                r.focus.setContentDescription(a.label + " 焦点设置，" + label);
                r.focus.setOnClickListener(view -> showFocusMode(a));
            }
            r.tryIt.setAlpha(Mirror.carShowing() ? 0.38f : 1f);
            return v;
        }
    }

    private static final class Row {
        ImageView icon;
        TextView label;
        Button tryIt, focus;
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }
}
