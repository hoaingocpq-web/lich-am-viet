package vn.amlich.app;

import android.app.DatePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RemoteViews;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class TabTools {
    static final String[][] TOOLS = {{"moon", "Tuần trăng"}, {"sync", "Google · Outlook"}, {"conv", "Đổi ngày"},
            {"age", "Tuổi & ngày tốt"}, {"widget", "Màn hình chờ"}, {"settings", "Cài đặt"}};

    static void build(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        Ui.Flow tabs = ui.flow();
        for (String[] t : TOOLS) {
            boolean on = t[0].equals(a.tool);
            TextView b = ui.bold(t[1], 13, on ? 0xFFFFFFFF : Ui.INK);
            b.setBackground(on ? Ui.round(Ui.RED, ui.dp(20)) : ui.roundStroke(Ui.PAPER2, Ui.BORDER, 20));
            b.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6));
            b.setOnClickListener(v -> a.openTool(t[0]));
            tabs.addView(b);
        }
        tabs.setPadding(0, 0, 0, ui.dp(10));
        body.addView(tabs);
        switch (a.tool) {
            case "sync": sync(a, body); break;
            case "conv": conv(a, body); break;
            case "age": age(a, body); break;
            case "widget": widgets(a, body); break;
            case "settings": settings(a, body); break;
            default: moon(a, body);
        }
    }

    // ===================== Tuần trăng =====================
    static void moon(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        int today = DayInfo.todayJd();
        if (a.moonJd <= 0) a.moonJd = today;
        final int jd = a.moonJd;
        DayInfo i = DayInfo.of(jd);
        DayInfo.Moon p = i.moon();
        final int start = i.lunar.monthStartJd, len = i.monthLen;

        LinearLayout sky = ui.v();
        sky.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setColors(new int[]{0xFF1E2A44, Ui.NIGHT});
        g.setGradientRadius(ui.dp(260));
        g.setGradientCenter(0.5f, 0.3f);
        g.setCornerRadius(ui.dp(20));
        sky.setBackground(g);
        sky.setPadding(ui.dp(12), ui.dp(16), ui.dp(12), ui.dp(14));
        ImageView mi = new ImageView(a);
        mi.setImageBitmap(MoonDrawer.bitmap(ui.dp(200), p.angle, true));
        mi.setContentDescription(p.name + ", sáng " + Math.round(p.illum * 100) + "%");
        sky.addView(mi, new LinearLayout.LayoutParams(ui.dp(200), ui.dp(200)));
        TextView nm = a.serifBig(p.name, 20, Ui.MOONLIGHT);
        nm.setGravity(Gravity.CENTER);
        sky.addView(nm);
        TextView sub = ui.tv(DayInfo.WEEKDAY[i.weekday] + ", " + i.dateText() + " · âm " + i.lunarText(), 13, 0xCCE9E4D4);
        sky.addView(sub);
        LinearLayout stats = ui.h();
        String[][] st = {{Math.round(p.illum * 100) + "%", "được chiếu sáng"}, {String.format(java.util.Locale.US, "%.1f", p.age), "ngày tuổi trăng"},
                {p.rise, "mọc (ước tính)"}, {p.set, "lặn (ước tính)"}};
        for (String[] s : st) {
            LinearLayout c = ui.v();
            c.setGravity(Gravity.CENTER);
            c.addView(ui.bold(s[0], 16, Ui.MOONLIGHT));
            TextView l = ui.tv(s[1], 10, 0xBFE9E4D4);
            l.setGravity(Gravity.CENTER);
            c.addView(l);
            stats.addView(c, Ui.weight(1));
        }
        sky.addView(stats, ui.marginTop(10));
        TextView see = ui.tv(p.see, 13, 0xFFE9E4D4);
        see.setBackground(Ui.round(0x14FFFFFF, ui.dp(10)));
        see.setPadding(ui.dp(10), ui.dp(5), ui.dp(10), ui.dp(5));
        sky.addView(see, TabToday.wrapTop(ui, 8));
        body.addView(sky);

        LinearLayout ctl = ui.h();
        ctl.setPadding(0, ui.dp(10), 0, ui.dp(4));
        TextView prev = TabCalendar.navBtn(ui, "‹"), next = TabCalendar.navBtn(ui, "›");
        prev.setContentDescription("Tháng âm trước");
        next.setContentDescription("Tháng âm sau");
        SeekBar sb = new SeekBar(a);
        sb.setMax(len - 1);
        sb.setProgress(i.lunar.day - 1);
        sb.setContentDescription("Ngày âm lịch trong tháng");
        android.widget.Button play = ui.button(a.moonPlayer != null ? "Dừng" : "Chạy", true);
        ctl.addView(prev);
        ctl.addView(sb, Ui.weight(1));
        ctl.addView(next);
        LinearLayout.LayoutParams pl = Ui.wrap(); pl.leftMargin = ui.dp(6);
        ctl.addView(play, pl);
        body.addView(ctl);
        TextView hint = ui.tv("Tháng " + i.lunar.month + (i.lunar.leap ? " nhuận" : "") + " âm lịch năm " + DayInfo.yearName(i.lunar.year) + " (" + len + " ngày) · kéo thanh để xem từng ngày", 12, Ui.MUTED);
        hint.setGravity(Gravity.CENTER);
        body.addView(hint);

        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) { if (user) { a.moonJd = start + v; a.show(MainActivity.TAB_TOOLS); } }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        prev.setOnClickListener(v -> { int ps = DayInfo.of(start - 1).lunar.monthStartJd; a.moonJd = ps + Math.min(i.lunar.day, 29) - 1; a.show(MainActivity.TAB_TOOLS); });
        next.setOnClickListener(v -> { a.moonJd = start + len + Math.min(i.lunar.day, 29) - 1; a.show(MainActivity.TAB_TOOLS); });
        play.setOnClickListener(v -> {
            if (a.moonPlayer != null) { a.stopMoon(); a.show(MainActivity.TAB_TOOLS); return; }
            a.moonPlayer = new Runnable() {
                @Override public void run() {
                    a.moonJd++;
                    a.show(MainActivity.TAB_TOOLS);
                    if (a.moonPlayer != null) a.handler.postDelayed(this, 350);
                }
            };
            a.handler.postDelayed(a.moonPlayer, 350);
            a.show(MainActivity.TAB_TOOLS);
        });

        // Dải trăng cả tháng
        LinearLayout strip = ui.v();
        strip.setBackground(Ui.round(0xFF141B2D, ui.dp(14)));
        strip.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6));
        LinearLayout line = null;
        int fullJd = start;
        double best = -1;
        for (int k = 0; k < 30; k++) {
            if (k % 10 == 0) { line = ui.h(); strip.addView(line, Ui.match()); }
            LinearLayout cell = ui.v();
            cell.setGravity(Gravity.CENTER);
            if (k < len) {
                final int dj = start + k;
                DayInfo.Moon mm = DayInfo.of(dj).moon();
                if (mm.illum > best) { best = mm.illum; fullJd = dj; }
                ImageView im = new ImageView(a);
                im.setImageBitmap(MoonDrawer.bitmap(ui.dp(24), mm.angle, false));
                cell.addView(im, new LinearLayout.LayoutParams(ui.dp(24), ui.dp(24)));
                TextView t = ui.bold(String.valueOf(k + 1), 10, dj == today ? 0xFFFF8A7D : 0xFFC8C2B0);
                cell.addView(t);
                cell.setPadding(0, ui.dp(3), 0, ui.dp(3));
                if (dj == jd) cell.setBackground(ui.roundStroke(0x2EF7EBC0, Ui.MOONLIGHT, 8));
                cell.setContentDescription("Âm " + (k + 1));
                cell.setOnClickListener(v -> { a.moonJd = dj; a.show(MainActivity.TAB_TOOLS); });
            }
            line.addView(cell, Ui.weight(1));
        }
        body.addView(strip, ui.marginTop(8));

        LinearLayout box = ui.box("Trong tháng này");
        box.addView(moonRow(a, "Trăng mới (sóc)", "Mùng 1, " + DayInfo.dateText(start), start));
        DayInfo fi = DayInfo.of(fullJd);
        box.addView(moonRow(a, "Tròn nhất", "Âm " + fi.lunar.day + ", " + fi.dateText() + (fi.lunar.day != 15 ? " (lệch rằm, bình thường)" : ""), fullJd));
        DayInfo.Moon tm = DayInfo.of(today).moon();
        box.addView(moonRow(a, "Hôm nay", tm.name + ", sáng " + Math.round(tm.illum * 100) + "%", today));
        box.addView(ui.tv("Pha trăng tính từ vị trí thật của Mặt Trăng lúc 19 giờ (giờ Việt Nam). Trăng đầu tháng sáng phía phải, cuối tháng sáng phía trái. Giờ mọc, lặn là ước tính.", 12, Ui.MUTED));
        body.addView(box);
    }

    static LinearLayout moonRow(MainActivity a, String t, String s, int jd) {
        LinearLayout r = a.ui.row(t, s, null, 0);
        ImageView im = new ImageView(a);
        im.setImageBitmap(MoonDrawer.bitmap(a.ui.dp(24), DayInfo.of(jd).moon().angle, false));
        r.addView(im);
        return r;
    }

    // ===================== Google · Outlook =====================
    static void sync(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        if (!DeviceCalendar.canRead(a)) {
            LinearLayout b = ui.v();
            b.setBackground(Ui.round(Ui.SOFT, ui.dp(14)));
            b.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
            b.addView(ui.bold("Kết nối Google Lịch và Outlook", 16, Ui.INK));
            b.addView(ui.tv("App đọc lịch của các tài khoản Google, Outlook (Microsoft 365, Exchange) đã đăng nhập trên điện thoại, hiện sự kiện ngay trong lịch âm. Bạn cũng có thể ghi ngày lễ âm, mùng 1, rằm, ngày giỗ vào Google hoặc Outlook.", 14, Ui.SUB));
            android.widget.Button go = ui.button("Cho phép truy cập lịch", true);
            go.setOnClickListener(v -> a.askCalendar());
            b.addView(go, TabToday.wrapTop(ui, 10));
            body.addView(b);
            body.addView(ui.tv("\nChưa có lịch Outlook? Cài app Outlook và bật \"Đồng bộ lịch\" trong cài đặt tài khoản của app, hoặc thêm tài khoản Exchange trong Cài đặt điện thoại → Tài khoản.", 13, Ui.MUTED));
            return;
        }
        List<DeviceCalendar.Cal> cals = DeviceCalendar.calendars(a);
        LinearLayout lb = ui.box("Lịch trên điện thoại");
        CheckBox show = new CheckBox(a);
        show.setText("Hiện sự kiện của các lịch này trong Lịch Âm Việt");
        show.setChecked(Prefs.showDevice(a));
        show.setOnCheckedChangeListener((v, c) -> { Prefs.setShowDevice(a, c); Widgets.updateAll(a); });
        lb.addView(show);
        final Set<String> sel = Prefs.calIds(a);
        if (cals.isEmpty()) lb.addView(ui.tv("Không tìm thấy lịch nào. Hãy thêm tài khoản Google hoặc Outlook vào điện thoại.", 14, Ui.MUTED));
        for (DeviceCalendar.Cal k : cals) {
            CheckBox cb = new CheckBox(a);
            cb.setText(k.name + "  ·  " + k.source() + "\n" + k.account);
            cb.setTextSize(14);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(0xFF000000 | k.color));
            cb.setChecked(sel.isEmpty() || sel.contains(String.valueOf(k.id)));
            cb.setOnCheckedChangeListener((v, c) -> {
                Set<String> s = Prefs.calIds(a);
                if (s.isEmpty()) for (DeviceCalendar.Cal x : cals) s.add(String.valueOf(x.id));
                if (c) s.add(String.valueOf(k.id)); else s.remove(String.valueOf(k.id));
                if (s.size() == cals.size()) s.clear();
                Prefs.setCalIds(a, s);
                Widgets.updateAll(a);
            });
            lb.addView(cb);
        }
        body.addView(lb);

        final List<DeviceCalendar.Cal> writable = new ArrayList<>();
        for (DeviceCalendar.Cal k : cals) if (k.writable) writable.add(k);
        LinearLayout wb = ui.box("Đưa lịch âm vào Google, Outlook");
        if (writable.isEmpty() || !DeviceCalendar.canWrite(a)) {
            wb.addView(ui.tv("Chưa có lịch nào cho phép ghi.", 14, Ui.MUTED));
        } else {
            List<String> names = new ArrayList<>();
            for (DeviceCalendar.Cal k : writable) names.add(k.name + " (" + k.source() + ")");
            Spinner target = new Spinner(a);
            target.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, names));
            wb.addView(ui.tv("Ghi vào lịch:", 13, Ui.MUTED));
            wb.addView(target);
            CheckBox le = check(a, "Lễ tết âm lịch", true), cung = check(a, "Mùng 1 và rằm (12 tháng tới)", true), mine = check(a, "Ngày giỗ, sự kiện âm của tôi", true);
            wb.addView(le); wb.addView(cung); wb.addView(mine);
            Spinner years = new Spinner(a);
            years.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, new String[]{"3 năm tới", "5 năm tới", "10 năm tới"}));
            years.setSelection(1);
            wb.addView(years);
            LinearLayout btns = ui.h();
            android.widget.Button write = ui.button("Ghi vào lịch", true), del = ui.button("Xóa bản đã ghi", false);
            btns.addView(write);
            LinearLayout.LayoutParams lp = Ui.wrap(); lp.leftMargin = ui.dp(8);
            btns.addView(del, lp);
            wb.addView(btns, ui.marginTop(8));
            write.setOnClickListener(v -> {
                final DeviceCalendar.Cal k = writable.get(target.getSelectedItemPosition());
                final int ny = new int[]{3, 5, 10}[years.getSelectedItemPosition()];
                final boolean bl = le.isChecked(), bc = cung.isChecked(), bm = mine.isChecked();
                write.setEnabled(false); write.setText("Đang ghi…");
                new Thread(() -> {
                    int n = DeviceCalendar.writeLunar(a, k.id, bl, bc, bm, ny, a.mine());
                    a.runOnUiThread(() -> {
                        write.setEnabled(true); write.setText("Ghi vào lịch");
                        Toast.makeText(a, n >= 0 ? "Đã ghi " + n + " sự kiện vào " + k.name + ". Mỗi sự kiện nhắc lúc 7 giờ sáng hôm trước." : "Chưa có quyền ghi lịch", Toast.LENGTH_LONG).show();
                    });
                }).start();
            });
            del.setOnClickListener(v -> {
                final DeviceCalendar.Cal k = writable.get(target.getSelectedItemPosition());
                new Thread(() -> {
                    int n = DeviceCalendar.deleteAppEvents(a, k.id);
                    a.runOnUiThread(() -> Toast.makeText(a, "Đã xóa " + Math.max(n, 0) + " sự kiện app đã ghi trong " + k.name, Toast.LENGTH_LONG).show());
                }).start();
            });
            wb.addView(ui.tv("Google và Outlook không tự lặp lại theo âm lịch, nên app tính sẵn đúng ngày dương cho từng năm. Ghi lại lần nữa sẽ thay bản cũ, không bị trùng.", 12, Ui.MUTED));
        }
        body.addView(wb);
    }

    static CheckBox check(MainActivity a, String t, boolean on) {
        CheckBox c = new CheckBox(a); c.setText(t); c.setChecked(on); return c;
    }

    // ===================== Đổi ngày =====================
    static void conv(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        LinearLayout s2l = ui.box("Dương lịch → Âm lịch");
        final TextView res1 = ui.tv("", 14, Ui.INK);
        final int[] pick = LunarCalendar.jdToDate(a.selJd > 0 ? a.selJd : DayInfo.todayJd());
        android.widget.Button choose = ui.button("Chọn ngày: " + DayInfo.pad(pick[0]) + "/" + DayInfo.pad(pick[1]) + "/" + pick[2], true);
        Runnable r1 = () -> {
            DayInfo i = DayInfo.of(LunarCalendar.jdFromDate(pick[0], pick[1], pick[2]));
            res1.setText(i.lunarText() + "/" + i.lunar.year + "\n" + DayInfo.WEEKDAY[i.weekday] + " · ngày " + i.canChiDay + ", tháng " + i.canChiMonth + ", năm " + i.canChiYear
                    + "\n" + (i.hoangDao ? "Hoàng đạo" : "Hắc đạo") + " · Trực " + i.truc + " · " + i.tiet);
        };
        choose.setOnClickListener(v -> new DatePickerDialog(a, (dp, y, m, d) -> {
            pick[0] = d; pick[1] = m + 1; pick[2] = y;
            choose.setText("Chọn ngày: " + DayInfo.pad(d) + "/" + DayInfo.pad(m + 1) + "/" + y);
            r1.run();
        }, pick[2], pick[1] - 1, pick[0]).show());
        r1.run();
        s2l.addView(choose, TabToday.wrapTop(ui, 4));
        s2l.addView(result(ui, res1), ui.marginTop(8));
        body.addView(s2l);

        LinearLayout l2s = ui.box("Âm lịch → Dương lịch");
        LinearLayout pk = ui.h();
        NumberPicker d = new NumberPicker(a); d.setMinValue(1); d.setMaxValue(30); d.setValue(1);
        NumberPicker m = new NumberPicker(a); m.setMinValue(1); m.setMaxValue(12); m.setValue(1);
        NumberPicker y = new NumberPicker(a); y.setMinValue(1900); y.setMaxValue(2199); y.setValue(DayInfo.of(DayInfo.todayJd()).lunar.year + 1);
        y.setWrapSelectorWheel(false);
        pk.addView(col(ui, "Ngày", d), Ui.weight(1));
        pk.addView(col(ui, "Tháng", m), Ui.weight(1));
        pk.addView(col(ui, "Năm", y), Ui.weight(1));
        l2s.addView(pk);
        CheckBox leap = check(a, "Tháng nhuận", false);
        l2s.addView(leap);
        final TextView res2 = ui.tv("", 14, Ui.INK);
        android.widget.Button go = ui.button("Đổi sang dương lịch", true);
        Runnable r2 = () -> {
            int jd = LunarCalendar.lunarToJd(d.getValue(), m.getValue(), y.getValue(), leap.isChecked());
            if (jd < 0) { res2.setText("Năm " + y.getValue() + " không có tháng " + m.getValue() + " nhuận. Bỏ chọn \"Tháng nhuận\" rồi thử lại."); return; }
            DayInfo i = DayInfo.of(jd);
            if (i.lunar.day != d.getValue()) { res2.setText("Tháng " + m.getValue() + " âm năm " + y.getValue() + " chỉ có 29 ngày. Hãy chọn ngày 1 đến 29."); return; }
            res2.setText(i.dateText() + "\n" + DayInfo.WEEKDAY[i.weekday] + " · ngày " + i.canChiDay + " · " + Holidays.inDays(jd - DayInfo.todayJd()).toLowerCase());
        };
        go.setOnClickListener(v -> r2.run());
        r2.run();
        l2s.addView(go, TabToday.wrapTop(ui, 4));
        l2s.addView(result(ui, res2), ui.marginTop(8));
        body.addView(l2s);
    }

    static View col(Ui ui, String label, View v) {
        LinearLayout c = ui.v();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(ui.tv(label, 13, Ui.MUTED));
        c.addView(v);
        return c;
    }

    static View result(Ui ui, TextView t) {
        t.setBackground(Ui.round(Ui.SOFT, ui.dp(14)));
        t.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));
        t.setLineSpacing(0, 1.2f);
        return t;
    }

    // ===================== Tuổi & ngày tốt =====================
    static void age(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        int birth = Prefs.birth(a), today = DayInfo.todayJd();
        DayInfo.Age age = DayInfo.age(birth);
        LinearLayout b = ui.box("Tuổi của bạn");
        LinearLayout row = ui.h();
        EditText et = new EditText(a);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(birth));
        et.setHint("Năm sinh");
        row.addView(et, Ui.weight(1));
        android.widget.Button save = ui.button("Lưu năm sinh", true);
        row.addView(save);
        b.addView(row);
        save.setOnClickListener(v -> {
            try {
                int yv = Integer.parseInt(et.getText().toString().trim());
                if (yv < 1900 || yv > 2100) throw new NumberFormatException();
                Prefs.setBirth(a, yv);
                Widgets.updateAll(a);
                a.show(MainActivity.TAB_TOOLS);
            } catch (NumberFormatException e) { Toast.makeText(a, "Năm sinh từ 1900 đến 2100", Toast.LENGTH_SHORT).show(); }
        });
        TextView res = ui.tv("", 14, Ui.INK);
        android.text.SpannableString ss = new android.text.SpannableString(age.name + "\nMệnh " + age.napam + " · cầm tinh con " + DayInfo.CON_GIAP[age.chi]);
        ss.setSpan(new android.text.style.RelativeSizeSpan(1.5f), 0, age.name.length(), 0);
        ss.setSpan(new android.text.style.ForegroundColorSpan(Ui.RED), 0, age.name.length(), 0);
        ss.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, age.name.length(), 0);
        res.setText(ss);
        b.addView(result(ui, res), ui.marginTop(8));
        b.addView(ui.tv("Nhập năm sinh âm lịch (người sinh tháng 1, 2 dương có thể thuộc năm âm trước).", 12, Ui.MUTED));
        body.addView(b);

        LinearLayout wk = ui.box("7 ngày tới với tuổi " + DayInfo.CHI[age.chi]);
        for (int k = 0; k < 7; k++) {
            DayInfo i = DayInfo.of(today + k);
            DayInfo.Rating r = i.rate(birth);
            wk.addView(ui.row(DayInfo.WEEKDAY[i.weekday] + " " + DayInfo.pad(i.day) + "/" + DayInfo.pad(i.month),
                    "Âm " + i.lunarText() + " · " + i.canChiDay + " · " + r.why, r.label, Ui.RATE_COLORS[r.r]));
        }
        body.addView(wk);

        LinearLayout gd = ui.box("Tìm ngày tốt");
        Ui.Flow pf = ui.flow();
        for (int k = 0; k < Holidays.PURPOSES.length; k++) {
            boolean on = k == a.purpose;
            TextView t = ui.bold(Holidays.PURPOSES[k], 13, on ? 0xFFFFFFFF : Ui.INK);
            t.setBackground(on ? Ui.round(Ui.RED, ui.dp(20)) : ui.roundStroke(Ui.PAPER2, Ui.BORDER, 20));
            t.setPadding(ui.dp(11), ui.dp(5), ui.dp(11), ui.dp(5));
            final int kk = k;
            t.setOnClickListener(v -> { a.purpose = kk; a.show(MainActivity.TAB_TOOLS); });
            pf.addView(t);
        }
        gd.addView(pf);
        List<DayInfo> days = Holidays.goodDays(today, a.purpose, birth, 6);
        if (days.isEmpty()) gd.addView(ui.tv("Không tìm thấy ngày phù hợp trong 4 tháng tới", 14, Ui.MUTED));
        for (DayInfo i : days) {
            LinearLayout r = ui.row(DayInfo.WEEKDAY[i.weekday] + ", " + i.dateText(), "Âm " + i.lunarText() + " · " + i.canChiDay + " · " + i.than + " · Trực " + i.truc,
                    Holidays.inDays(i.jd - today), Ui.RED);
            r.setOnClickListener(v -> { a.selJd = i.jd; a.show(MainActivity.TAB_TODAY); });
            gd.addView(r);
        }
        gd.addView(ui.tv("Chọn ngày hoàng đạo, trực hợp việc, tránh Tam nương, Nguyệt kỵ và ngày xung hại với tuổi. Chỉ để tham khảo.", 12, Ui.MUTED));
        body.addView(gd);
    }

    // ===================== Tiện ích màn hình =====================
    static void widgets(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        AppWidgetManager mgr = AppWidgetManager.getInstance(a);
        boolean canPin = mgr.isRequestPinAppWidgetSupported();

        // ---- Gửi chức năng ra màn hình chờ ----
        LinearLayout sc = ui.box("Gửi chức năng ra màn hình chờ");
        sc.addView(ui.tv("Tạo biểu tượng trên màn hình chờ, chạm vào là mở thẳng chức năng đó. Giữ lâu biểu tượng app Lịch Âm Việt cũng có menu nhanh.", 13, Ui.SUB));
        for (Object[] it : Shortcuts.ITEMS) {
            LinearLayout r = ui.h();
            r.setPadding(0, ui.dp(6), 0, ui.dp(6));
            ImageView ic = new ImageView(a);
            ic.setImageBitmap(Shortcuts.iconBitmap(a, it));
            r.addView(ic, new LinearLayout.LayoutParams(ui.dp(40), ui.dp(40)));
            TextView name = ui.bold((String) it[1], 15, Ui.INK);
            name.setPadding(ui.dp(12), 0, 0, 0);
            r.addView(name, Ui.weight(1));
            android.widget.Button send = ui.button("Gửi ra màn hình", false);
            send.setOnClickListener(v -> {
                if (!Shortcuts.pin(a, it)) Toast.makeText(a, "Màn hình chính của máy không cho thêm lối tắt. Hãy giữ lâu biểu tượng app để dùng menu nhanh.", Toast.LENGTH_LONG).show();
            });
            r.addView(send);
            sc.addView(r);
        }
        body.addView(sc);

        // ---- Màn hình khóa ----
        LinearLayout lk = ui.box("Màn hình khóa");
        CheckBox lock = check(a, "Hiện ngày âm, đếm ngược và giờ tốt trên màn hình khóa", Prefs.lockScreen(a));
        lock.setOnCheckedChangeListener((v, c) -> {
            Prefs.setLockScreen(a, c);
            if (c) a.askNotifications();
            Notifier.lockScreen(a);
        });
        lk.addView(lock);
        lk.addView(ui.tv("Dùng một thông báo cố định, tự cập nhật lúc nửa đêm. Nếu không thấy, vào Cài đặt điện thoại → Màn hình khóa → Thông báo, chọn hiện nội dung.", 12, Ui.MUTED));
        body.addView(lk);

        LinearLayout wh = ui.box("Tiện ích (widget)");
        wh.addView(ui.tv(canPin
                ? "Bấm \"Thêm vào màn hình\" rồi chọn Thêm. Hoặc giữ lâu màn hình chờ → Tiện ích (Widget) → Lịch Âm Việt."
                : "Giữ lâu vào chỗ trống trên màn hình chờ → Tiện ích (Widget) → tìm Lịch Âm Việt → kéo tiện ích ra màn hình.", 14, Ui.SUB));
        body.addView(wh);
        Prefs.Style def = Prefs.defStyle(a);
        for (int k = 0; k < Widgets.COUNT_KINDS; k++) {
            LinearLayout card = ui.v();
            card.setBackground(Ui.round(0xFFFFFFFF, ui.dp(18)));
            card.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
            FrameLayout prev = new FrameLayout(a);
            GradientDrawable wall = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF2B3A55, 0xFF6B5B7B, 0xFFC97B6B, 0xFF22302A});
            wall.setCornerRadius(ui.dp(14));
            prev.setBackground(wall);
            prev.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
            try {
                android.os.Bundle opt = new android.os.Bundle();
                int wDp = Widgets.W[k] == 4 ? 300 : 150;
                opt.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp);
                opt.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, Widgets.PREVIEW_H[k]);
                RemoteViews rv = Widgets.build(a, -1, k, def, opt);
                View v = rv.apply(a, prev);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ui.dp(wDp), ui.dp(Widgets.PREVIEW_H[k]));
                lp.gravity = Gravity.CENTER_HORIZONTAL;
                prev.addView(v, lp);
            } catch (Exception e) {
                prev.addView(ui.tv("Xem trước không khả dụng", 13, 0xFFFFFFFF));
            }
            card.addView(prev, Ui.match());
            LinearLayout cap = ui.h();
            cap.setPadding(0, ui.dp(8), 0, 0);
            LinearLayout txt = ui.v();
            txt.addView(ui.bold(Widgets.NAMES[k] + "  ·  " + Widgets.SIZES[k], 15, Ui.INK));
            txt.addView(ui.tv(Widgets.DESC[k], 12, Ui.MUTED));
            cap.addView(txt, Ui.weight(1));
            if (canPin) {
                android.widget.Button add = ui.button("Thêm vào màn hình", true);
                final int kk = k;
                add.setOnClickListener(v -> {
                    boolean ok = mgr.requestPinAppWidget(new ComponentName(a, Widgets.PROVIDERS[kk]), null, null);
                    if (!ok) Toast.makeText(a, "Màn hình chính không hỗ trợ thêm nhanh. Hãy giữ lâu màn hình chính → Tiện ích.", Toast.LENGTH_LONG).show();
                });
                cap.addView(add);
            }
            card.addView(cap);
            body.addView(card, ui.marginTop(12));
        }

        LinearLayout st = ui.box("Kiểu mặc định cho tiện ích");
        styleEditor(a, st, def, s -> {
            Prefs.setDefStyle(a, s);
        });
        android.widget.Button apply = ui.button("Áp dụng cho tất cả tiện ích đang có", true);
        apply.setOnClickListener(v -> {
            Prefs.Style s = Prefs.defStyle(a);
            for (int id : Widgets.allIds(a)) Prefs.setWidgetStyle(a, id, s);
            Widgets.updateAll(a);
            a.show(MainActivity.TAB_TOOLS);
            Toast.makeText(a, "Đã cập nhật tiện ích", Toast.LENGTH_SHORT).show();
        });
        st.addView(apply, TabToday.wrapTop(ui, 8));
        st.addView(ui.tv("Trên Android 12 trở lên, giữ lâu một tiện ích → biểu tượng bút để chỉnh riêng tiện ích đó.", 12, Ui.MUTED));
        body.addView(st, ui.marginTop(12));
    }

    interface StyleCb { void on(Prefs.Style s); }

    /** Bộ chỉnh độ mờ, màu chữ, màu nền (dùng ở đây và màn hình tùy chỉnh widget). */
    static void styleEditor(android.app.Activity a, LinearLayout parent, Prefs.Style s, StyleCb cb) {
        Ui ui = new Ui(a);
        final TextView al = ui.bold("Độ mờ nền: " + s.alpha + "%", 14, Ui.INK);
        parent.addView(al);
        SeekBar sb = new SeekBar(a);
        sb.setMax(18);
        sb.setProgress(s.alpha / 5);
        sb.setContentDescription("Độ mờ nền");
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean u) { s.alpha = v * 5; al.setText("Độ mờ nền: " + s.alpha + "%"); cb.on(s); }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) {}
        });
        parent.addView(sb);
        parent.addView(segRow(ui, "Màu chữ", new String[]{"Trắng", "Tối"}, s.dark ? 1 : 0, i -> { s.dark = i == 1; cb.on(s); }));
        int[] bgs = {0xFF000000, 0xFFFFFFFF, 0xFFF4E6CC, 0xFF7A1C1C};
        int cur = 0;
        for (int i = 0; i < bgs.length; i++) if ((bgs[i] & 0xFFFFFF) == (s.bg & 0xFFFFFF)) cur = i;
        parent.addView(segRow(ui, "Màu nền", new String[]{"Đen", "Trắng", "Giấy dó", "Đỏ son"}, cur, i -> { s.bg = bgs[i]; cb.on(s); }));
    }

    interface IntCb { void on(int i); }

    static View segRow(Ui ui, String label, String[] opts, int sel, IntCb cb) {
        LinearLayout row = ui.v();
        row.setPadding(0, ui.dp(8), 0, 0);
        row.addView(ui.bold(label, 14, Ui.INK));
        Ui.Flow f = ui.flow();
        final List<TextView> btns = new ArrayList<>();
        for (int i = 0; i < opts.length; i++) {
            TextView t = ui.bold(opts[i], 13, Ui.INK);
            t.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6));
            final int k = i;
            t.setOnClickListener(v -> {
                for (int j = 0; j < btns.size(); j++) paintSeg(ui, btns.get(j), j == k);
                cb.on(k);
            });
            btns.add(t);
            paintSeg(ui, t, i == sel);
            f.addView(t);
        }
        f.setPadding(0, ui.dp(4), 0, 0);
        row.addView(f);
        return row;
    }

    static void paintSeg(Ui ui, TextView t, boolean on) {
        t.setTextColor(on ? 0xFFFFFFFF : Ui.INK);
        t.setBackground(on ? Ui.round(Ui.INK, ui.dp(20)) : ui.roundStroke(Ui.PAPER2, Ui.BORDER, 20));
    }

    // ===================== Cài đặt =====================
    static void settings(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        LinearLayout sb = ui.box("Slogan");
        EditText et = new EditText(a);
        et.setHint("Để trống: tự đổi câu mỗi ngày");
        et.setText(Prefs.slogan(a));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        sb.addView(et);
        LinearLayout r = ui.h();
        android.widget.Button save = ui.button("Lưu slogan", true), auto = ui.button("Dùng câu tự đổi", false);
        r.addView(save);
        LinearLayout.LayoutParams lp = Ui.wrap(); lp.leftMargin = ui.dp(8);
        r.addView(auto, lp);
        sb.addView(r);
        save.setOnClickListener(v -> { Prefs.setSlogan(a, et.getText().toString().trim()); Widgets.updateAll(a); Toast.makeText(a, "Đã lưu slogan", Toast.LENGTH_SHORT).show(); });
        auto.setOnClickListener(v -> { et.setText(""); Prefs.setSlogan(a, ""); Widgets.updateAll(a); Toast.makeText(a, "Slogan sẽ tự đổi mỗi ngày", Toast.LENGTH_SHORT).show(); });
        body.addView(sb);

        LinearLayout nb = ui.box("Nhắc nhở");
        CheckBox on = check(a, "Nhắc mùng 1, rằm, ngày lễ và sự kiện của tôi", Prefs.notify(a));
        nb.addView(on);
        LinearLayout hr = ui.h();
        hr.addView(ui.tv("Giờ nhắc mỗi ngày", 14, Ui.INK), Ui.weight(1));
        NumberPicker hp = new NumberPicker(a);
        hp.setMinValue(0); hp.setMaxValue(23); hp.setValue(Prefs.notifyHour(a));
        hp.setFormatter(v -> DayInfo.pad(v) + ":00");
        hr.addView(hp);
        nb.addView(hr);
        on.setOnCheckedChangeListener((v, c) -> { Prefs.setNotify(a, c); if (c) a.askNotifications(); Scheduler.ensure(a); });
        hp.setOnValueChangedListener((p, o, n) -> { Prefs.setNotifyHour(a, n); Scheduler.ensure(a); });
        nb.addView(ui.tv("Thông báo báo trước một ngày khi sắp tới mùng 1, rằm, ngày lễ; và nhắc trong ngày có sự kiện.", 12, Ui.MUTED));
        android.widget.Button test = ui.button("Gửi thử thông báo", false);
        test.setOnClickListener(v -> { a.askNotifications(); Notifier.post(a, true); });
        nb.addView(test, TabToday.wrapTop(ui, 8));
        body.addView(nb);

        LinearLayout ab = ui.box("Giới thiệu");
        String ver = "";
        try { ver = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; } catch (Exception ignored) {}
        ab.addView(ui.tv("Lịch Âm Việt " + ver + "\nÂm lịch tính theo thuật toán thiên văn (múi giờ Việt Nam, UTC+7), chạy hoàn toàn trên máy, không cần mạng.", 13, Ui.SUB));
        body.addView(ab);
    }
}
