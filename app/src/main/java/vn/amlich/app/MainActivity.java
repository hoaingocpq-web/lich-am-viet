package vn.amlich.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    static final int TAB_TODAY = 0, TAB_CAL = 1, TAB_HOLI = 2, TAB_TOOLS = 3;
    static final String EXTRA_TAB = "tab", EXTRA_TOOL = "tool";
    static final int REQ_CAL = 11, REQ_NOTI = 12, REQ_LOC = 13, REQ_BG_LOC = 14, REQ_PHOTO = 21;

    Ui ui;
    private FrameLayout content;
    private final TextView[] navItems = new TextView[4];
    int tab = TAB_TODAY;
    String tool = "moon";
    int selJd = -1, viewY, viewM, moonJd = -1, purpose = 0;
    final Handler handler = new Handler(Looper.getMainLooper());
    final List<Runnable> tickers = new ArrayList<>();
    Runnable moonPlayer;
    private ScrollView scroll;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            for (Runnable r : new ArrayList<>(tickers)) r.run();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
        int[] d = LunarCalendar.jdToDate(DayInfo.todayJd());
        viewY = d[2]; viewM = d[1];

        LinearLayout root = ui.v();
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(Ui.PAPER);
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        View line = new View(this);
        line.setBackgroundColor(Ui.LINE);
        root.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1)));
        LinearLayout nav = ui.h();
        nav.setBackgroundColor(Ui.PAPER2);
        String[] names = {"Hôm nay", "Lịch", "Lễ tết", "Tiện ích"};
        String[] icons = {"◉", "▦", "✦", "☰"};
        for (int i = 0; i < 4; i++) {
            TextView t = ui.bold(icons[i] + "\n" + names[i], 12, Ui.MUTED);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, ui.dp(8), 0, ui.dp(10));
            final int k = i;
            t.setOnClickListener(v -> { if (k == TAB_TODAY) selJd = -1; show(k); });
            navItems[i] = t;
            nav.addView(t, Ui.weight(1));
        }
        root.addView(nav, Ui.match());
        setContentView(root);
        getWindow().setStatusBarColor(Ui.PAPER);
        getWindow().setNavigationBarColor(Ui.PAPER2);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        Prefs.migrate(this);
        Prefs.migrate3(this, android.appwidget.AppWidgetManager.getInstance(this).getAppWidgetIds(new android.content.ComponentName(this, ClockWidget.class)));
        Weather.registerMove(this);
        applyIntent(getIntent());
        Scheduler.ensure(this);
        Widgets.updateAll(this);
        Notifier.lockScreen(this);
        Shortcuts.publishDynamic(this);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        applyIntent(i);
        show(tab);
    }

    private void applyIntent(Intent i) {
        if (i == null) return;
        tab = i.getIntExtra(EXTRA_TAB, tab);
        String t = i.getStringExtra(EXTRA_TOOL);
        if (t != null) tool = t;
        if (tab == TAB_TODAY && i.hasExtra(EXTRA_TAB)) selJd = -1;
        String act = i.getStringExtra(Shortcuts.EXTRA_DO);
        if ("add".equals(act)) handler.postDelayed(() -> TabHolidays.addDialog(this), 300);
        i.removeExtra(Shortcuts.EXTRA_DO);
    }

    @Override protected void onResume() {
        super.onResume();
        show(tab);
        if (Weather.hasLocationPermission(this) && Weather.stale(this, 30 * 60_000L)
                && (Prefs.lockWall(this) || Widgets.hasKind(this, Widgets.CLOCK) || "settings".equals(tool))) {
            Weather.requestFresh(this, () -> { Widgets.updateAll(this); if (Prefs.lockWall(this)) LockWallpaper.apply(this, false); });
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        stopMoon();
        Widgets.updateAll(this);
    }

    void stopMoon() {
        if (moonPlayer != null) { handler.removeCallbacks(moonPlayer); moonPlayer = null; }
    }

    /** Dựng lại tab. */
    void show(int t) {
        if (t != TAB_TOOLS || !"moon".equals(tool)) stopMoon();
        boolean same = t == tab && scroll != null;
        int y = same ? scroll.getScrollY() : 0;
        tab = t;
        tickers.clear();
        content.removeAllViews();
        scroll = new ScrollView(this);
        LinearLayout body = ui.v();
        body.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(20));
        scroll.addView(body);
        content.addView(scroll);
        switch (t) {
            case TAB_TODAY: TabToday.build(this, body); break;
            case TAB_CAL: TabCalendar.build(this, body); break;
            case TAB_HOLI: TabHolidays.build(this, body); break;
            default: TabTools.build(this, body); break;
        }
        for (int i = 0; i < 4; i++) navItems[i].setTextColor(i == t ? Ui.RED : Ui.MUTED);
        if (same) { final int yy = y; scroll.post(() -> scroll.scrollTo(0, yy)); }
        for (Runnable r : tickers) r.run();
    }

    void openTool(String name) { tool = name; show(TAB_TOOLS); }

    // ---------- Dữ liệu dùng chung ----------
    List<Holidays.Event> mine() { return Prefs.mine(this); }
    List<Holidays.Event> allEvents() { return EventSource.all(this); }

    List<DeviceCalendar.Ev> deviceEvents(int from, int to) {
        if (!Prefs.showDevice(this) || !DeviceCalendar.canRead(this)) return new ArrayList<>();
        return DeviceCalendar.events(this, from, to, Prefs.calIds(this));
    }

    Set<Integer> eventDays(int from, int to, List<Holidays.Event> list) {
        Set<Integer> s = new HashSet<>();
        for (int j = from; j <= to; j++) if (!Holidays.on(j, list).isEmpty()) s.add(j);
        return s;
    }

    // ---------- Quyền ----------
    void askCalendar() {
        requestPermissions(new String[]{android.Manifest.permission.READ_CALENDAR, android.Manifest.permission.WRITE_CALENDAR}, REQ_CAL);
    }

    void askLocation() {
        requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
    }

    /** Quyền vị trí "Cho phép mọi lúc" để tự cập nhật thời tiết khi di chuyển. */
    void askBackgroundLocation() {
        if (!Weather.hasLocationPermission(this)) { askLocation(); return; }
        if (android.os.Build.VERSION.SDK_INT >= 29 && !Weather.hasBackground(this)) {
            android.widget.Toast.makeText(this, "Chọn \"Cho phép mọi lúc\" để thời tiết tự đổi khi bạn di chuyển", android.widget.Toast.LENGTH_LONG).show();
            requestPermissions(new String[]{"android.permission.ACCESS_BACKGROUND_LOCATION"}, REQ_BG_LOC);
        }
    }

    void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        try { startActivityForResult(i, REQ_PHOTO); } catch (Exception e) {
            android.widget.Toast.makeText(this, "Không mở được thư viện ảnh", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PHOTO && res == RESULT_OK && data != null && data.getData() != null) {
            if (LockWallpaper.savePhoto(this, data.getData())) {
                Prefs.setLockWall(this, true);
                Scheduler.ensure(this);
                Scheduler.refreshAsync(this, true, () -> runOnUiThread(() -> show(tab)));
                android.widget.Toast.makeText(this, "Đã chọn ảnh. Đang vẽ hình nền màn hình khóa…", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    void askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTI);
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        Weather.registerMove(this);
        if (code == REQ_LOC && Weather.hasLocationPermission(this) && Prefs.autoMove(this)) askBackgroundLocation();
        if (code == REQ_LOC && Weather.hasLocationPermission(this)) {
            Weather.requestFresh(this, () -> runOnUiThread(() -> { Widgets.updateAll(this); show(tab); }));
        }
        EventSource.invalidate();
        show(tab);
        Widgets.updateAll(this);
    }

    // ---------- Thẻ đếm ngược (ngày do người dùng chọn, mặc định Tết) ----------
    View tetCard() {
        final int today = DayInfo.todayJd();
        final Countdown cd = Prefs.countdown(this, -1);
        final int target = cd.targetJd(today);
        LinearLayout card = ui.v();
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFFB71C1C, 0xFFE0532F});
        g.setCornerRadius(ui.dp(20));
        card.setBackground(g);
        card.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
        LinearLayout top = ui.h();
        TextView lbl = ui.bold(target < today ? "ĐÃ QUA" : "ĐẾM NGƯỢC ĐẾN", 12, 0xD9FFF6E5);
        lbl.setLetterSpacing(0.08f);
        top.addView(lbl, Ui.weight(1));
        TextView change = ui.bold("Đổi ngày ✎", 12, 0xFFFFF6E5);
        change.setBackground(Ui.round(0x33000000, ui.dp(14)));
        change.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        change.setContentDescription("Chọn ngày khác để đếm ngược");
        change.setOnClickListener(v -> CountdownPicker.show(this, c -> {
            Prefs.setCountdown(this, -1, c);
            Notifier.lockScreen(this);
            show(tab);
        }));
        top.addView(change);
        card.addView(top);
        TextView title = ui.tv(cd.title(today), 22, 0xFFFFF6E5);
        title.setTypeface(ui.serif);
        card.addView(title);
        LinearLayout row = ui.h();
        final TextView[] vals = new TextView[4];
        String[] units = {"ngày", "giờ", "phút", "giây"};
        for (int i = 0; i < 4; i++) {
            LinearLayout b = ui.v();
            b.setGravity(Gravity.CENTER);
            b.setBackground(Ui.round(0x2E000000, ui.dp(12)));
            b.setPadding(0, ui.dp(6), 0, ui.dp(6));
            vals[i] = ui.tv("00", 26, 0xFFFFF6E5);
            vals[i].setTypeface(ui.serif);
            b.addView(vals[i]);
            b.addView(ui.tv(units[i], 11, 0xD9FFF6E5));
            LinearLayout.LayoutParams lp = Ui.weight(1);
            if (i > 0) lp.leftMargin = ui.dp(6);
            row.addView(b, lp);
        }
        card.addView(row, ui.marginTop(8));
        if (cd.isTet()) {
            android.widget.ProgressBar pb = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(1000);
            double prog = Holidays.lunarYearProgress(today);
            pb.setProgress((int) (prog * 1000));
            pb.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFF7C948));
            pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x66FFFFFF));
            card.addView(pb, ui.marginTop(8));
            card.addView(ui.tv(cd.sub(today) + " · năm âm lịch đã qua " + Math.round(prog * 100) + "%", 12, 0xE6FFF6E5));
        } else {
            TextView sub = ui.tv(cd.sub(today), 12, 0xE6FFF6E5);
            sub.setPadding(0, ui.dp(8), 0, 0);
            card.addView(sub);
        }
        final long tMs = DeviceCalendar.jdToMillisLocal(target);
        tickers.add(() -> {
            long ms = Math.abs(tMs - System.currentTimeMillis());
            long s = ms / 1000;
            long[] v = {s / 86400, s % 86400 / 3600, s % 3600 / 60, s % 60};
            for (int i = 0; i < 4; i++) vals[i].setText(DayInfo.pad((int) v[i]));
        });
        return card;
    }

    TextView serifBig(String s, float sp, int color) {
        TextView t = ui.tv(s, sp, color);
        t.setTypeface(ui.serif);
        t.setIncludeFontPadding(false);
        return t;
    }

    static void setSp(TextView t, float sp) { t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); }
    static Typeface bold() { return Typeface.DEFAULT_BOLD; }
}
