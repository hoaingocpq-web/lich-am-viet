package vn.amlich.app;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Màn hình tùy chỉnh khi thêm (hoặc chỉnh lại) một widget. */
public class WidgetConfigActivity extends Activity {
    private int id = AppWidgetManager.INVALID_APPWIDGET_ID, kind;
    private Prefs.Style style;
    private FrameLayout preview;
    private Ui ui;
    private boolean lightWall;
    private Countdown countdown;
    private TextView cdLabel;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setResult(RESULT_CANCELED);
        Bundle ex = getIntent().getExtras();
        if (ex != null) id = ex.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }
        kind = Widgets.kindOf(this, id);
        style = Prefs.widgetStyle(this, id, kind);
        ui = new Ui(this);

        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        sv.setBackgroundColor(0xFFF4F1F6);
        LinearLayout body = ui.v();
        body.setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(20));
        sv.addView(body);
        TextView t = ui.bold("Tùy chỉnh: " + Widgets.NAMES[kind] + "  " + Widgets.SIZES[kind], 19, 0xFF1C1B1F);
        body.addView(t);
        body.addView(ui.tv("Xem trước trên nền thử. Bấm vào khung để đổi nền sáng, tối.", 13, 0xFF6A6670));
        preview = new FrameLayout(this);
        preview.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        preview.setOnClickListener(v -> { lightWall = !lightWall; draw(); });
        body.addView(preview, ui.marginTop(10));

        if (kind == Widgets.COUNT || kind == Widgets.FULL) {
            countdown = Prefs.countdown(this, id);
            LinearLayout cc = ui.v();
            cc.setBackground(Ui.round(0xFFFFFFFF, ui.dp(16)));
            cc.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(14));
            cc.addView(ui.bold("Đếm ngược đến", 14, Ui.INK));
            cdLabel = ui.tv("", 14, Ui.SUB);
            cc.addView(cdLabel);
            android.widget.Button pick = ui.button("Chọn ngày đếm ngược", true);
            pick.setOnClickListener(v -> CountdownPicker.show(this, c -> { countdown = c; draw(); }));
            cc.addView(pick, TabToday.wrapTop(ui, 8));
            body.addView(cc, ui.marginTop(12));
        }

        if (kind == Widgets.CLOCK) {
            LinearLayout mc = ui.v();
            mc.setBackground(Ui.round(0xFFFFFFFF, ui.dp(16)));
            mc.setPadding(ui.dp(14), ui.dp(4), ui.dp(14), ui.dp(12));
            mc.addView(TabTools.segRow(ui, "Bên phải hiển thị", new String[]{"Lịch tháng", "Thời tiết"}, Prefs.clockMode(this, id), k -> {
                Prefs.setClockMode(this, id, k);
                if (k == 1 && !Weather.hasLocationPermission(this) && Prefs.weatherCity(this).isEmpty())
                    android.widget.Toast.makeText(this, "Mở app → Tiện ích → Cài đặt để bật Vị trí cho thời tiết", android.widget.Toast.LENGTH_LONG).show();
                draw();
            }));
            body.addView(mc, ui.marginTop(12));
        }

        LinearLayout card = ui.v();
        card.setBackground(Ui.round(0xFFFFFFFF, ui.dp(16)));
        card.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(14));
        TabTools.styleEditor(this, card, style, s -> draw());
        body.addView(card, ui.marginTop(12));

        LinearLayout btns = ui.h();
        btns.setGravity(Gravity.END);
        android.widget.Button cancel = ui.button("Hủy", false), ok = ui.button("Thêm vào màn hình", true);
        btns.addView(cancel);
        LinearLayout.LayoutParams lp = Ui.wrap(); lp.leftMargin = ui.dp(8);
        btns.addView(ok, lp);
        body.addView(btns, ui.marginTop(14));
        cancel.setOnClickListener(v -> finish());
        ok.setOnClickListener(v -> {
            Prefs.setWidgetStyle(this, id, style);
            if (countdown != null) Prefs.setCountdown(this, id, countdown);
            Prefs.setDefStyle(this, style);
            Widgets.update(this, AppWidgetManager.getInstance(this), id, kind);
            Scheduler.ensure(this);
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
            finish();
        });
        setContentView(sv);
        getWindow().setStatusBarColor(0xFFF4F1F6);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        draw();
    }

    private void draw() {
        GradientDrawable wall = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, lightWall
                ? new int[]{0xFFF6EBD4, 0xFFEAD9B5, 0xFFA9B59A, 0xFF6E8467}
                : new int[]{0xFF2B3A55, 0xFF6B5B7B, 0xFFC97B6B, 0xFF22302A});
        wall.setCornerRadius(ui.dp(18));
        preview.setBackground(wall);
        preview.removeAllViews();
        if (countdown != null) {
            Prefs.setCountdown(this, id, countdown);
            int t = DayInfo.todayJd();
            cdLabel.setText(countdown.title(t) + " · " + countdown.sub(t));
        }
        try {
            Bundle opt = AppWidgetManager.getInstance(this).getAppWidgetOptions(id);
            int wDp = Widgets.W[kind] == 4 ? 300 : 150;
            Bundle o = new Bundle(opt);
            o.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp);
            o.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, Widgets.PREVIEW_H[kind]);
            View v = Widgets.build(this, id, kind, style, o).apply(this, preview);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ui.dp(wDp), ui.dp(Widgets.PREVIEW_H[kind]));
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            preview.addView(v, lp);
        } catch (Exception e) {
            preview.addView(ui.tv("Không xem trước được", 14, 0xFFFFFFFF));
        }
    }
}
