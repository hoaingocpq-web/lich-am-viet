package vn.amlich.app;

import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

final class TabToday {
    static void build(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        int today = DayInfo.todayJd();
        int jd = a.selJd > 0 ? a.selJd : today;
        DayInfo i = DayInfo.of(jd);
        int birth = Prefs.birth(a);

        body.addView(ui.bold(Slogans.greeting(a), 17, Ui.INK));
        TextView sl = ui.tv("“ " + Slogans.forDay(today, Prefs.slogan(a)), 15, Ui.SUB);
        sl.setTypeface(ui.serifItalic);
        sl.setPadding(0, ui.dp(2), 0, ui.dp(10));
        body.addView(sl);

        LinearLayout dayRow = ui.h();
        TextView big = a.serifBig(String.valueOf(i.day), 84, Ui.RED);
        big.setShadowLayer(0.1f, 0, ui.dp(3), Ui.RED_SOFT);
        dayRow.addView(big);
        LinearLayout col = ui.v();
        col.setPadding(ui.dp(14), 0, 0, 0);
        col.addView(ui.bold(DayInfo.WEEKDAY[i.weekday], 22, Ui.RED));
        col.addView(ui.tv("Tuần " + i.isoWeek() + " · Tháng " + i.month + "/" + i.year, 13, Ui.SUB));
        LinearLayout lunarRow = ui.h();
        SpannableString ls = new SpannableString("Âm lịch " + i.lunarText() + " · Năm " + i.canChiYear);
        ls.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, 8 + i.lunarText().length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        lunarRow.addView(ui.tv(ls, 13, Ui.SUB));
        ImageView moon = new ImageView(a);
        moon.setImageBitmap(MoonDrawer.bitmap(ui.dp(22), i.moon().angle, false));
        moon.setPadding(ui.dp(6), 0, 0, 0);
        moon.setContentDescription("Xem tuần trăng");
        moon.setOnClickListener(v -> { a.moonJd = jd; a.openTool("moon"); });
        lunarRow.addView(moon);
        col.addView(lunarRow);
        dayRow.addView(col, Ui.weight(1));
        body.addView(dayRow);

        if (jd != today) {
            android.widget.Button back = ui.button("← Về hôm nay", false);
            back.setOnClickListener(v -> { a.selJd = -1; a.show(MainActivity.TAB_TODAY); });
            body.addView(back, wrapTop(ui, 8));
        }

        Ui.Flow chips = ui.flow();
        chips.addView(ui.chip((i.hoangDao ? "✓ Hoàng đạo · " : "✕ Hắc đạo · ") + i.than, i.hoangDao ? Ui.GOOD_BG : Ui.BAD_BG, i.hoangDao ? Ui.GOOD : Ui.BAD));
        chips.addView(ui.chip("Trực " + i.truc, i.trucTot ? Ui.GOOD_BG : Ui.NEU_BG, i.trucTot ? Ui.GOOD : Ui.SUB));
        chips.addView(ui.chip(i.tiet, Ui.NEU_BG, Ui.SUB));
        List<Holidays.Event> evs = Holidays.on(jd, a.allEvents());
        for (Holidays.Event e : evs) chips.addView(ui.chip(e.name, Ui.BAD_BG, Ui.BAD));
        List<DeviceCalendar.Ev> dayEvents = a.deviceEvents(jd, jd);
        for (DeviceCalendar.Ev e : dayEvents) if (e.allDay) chips.addView(ui.chip(e.title + " · " + e.source, 0xFFE3EDFD, 0xFF1A56C4));
        chips.setPadding(0, ui.dp(10), 0, ui.dp(4));
        body.addView(chips);
        for (Holidays.Event e : evs) if (!e.note.isEmpty()) body.addView(ui.tv(e.name + ": " + e.note, 12, Ui.MUTED));

        // Lịch họp (Outlook, Teams, Google) trong ngày
        List<DeviceCalendar.Ev> meets = new ArrayList<>();
        for (DeviceCalendar.Ev e : dayEvents) if (!e.allDay) meets.add(e);
        if (!meets.isEmpty()) {
            LinearLayout mb = ui.box(jd == today ? "Lịch họp hôm nay" : "Lịch họp ngày này");
            for (DeviceCalendar.Ev e : meets) mb.addView(meetingRow(a, e));
            body.addView(mb);
        } else if (!DeviceCalendar.canRead(a)) {
            LinearLayout mb = ui.box("Lịch họp");
            TextView hint = ui.tv("Hiện lịch họp MS Teams, Outlook, Google: chạm để cho phép truy cập lịch.", 13, Ui.BLUE);
            hint.setOnClickListener(v -> a.openTool("sync"));
            mb.addView(hint);
            body.addView(mb);
        }

        DayInfo.Age age = DayInfo.age(birth);
        DayInfo.Rating rt = i.rate(birth);
        LinearLayout ab = ui.box("Tuổi " + age.name + " (" + birth + ")");
        SpannableString rs = new SpannableString("Ngày này với bạn: " + rt.label + " · " + rt.why);
        rs.setSpan(new ForegroundColorSpan(Ui.RATE_COLORS[rt.r]), 18, 18 + rt.label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        rs.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 18, 18 + rt.label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ab.addView(ui.tv(rs, 14, Ui.INK));
        TextView change = ui.bold("Đổi năm sinh ›", 13, Ui.RED);
        change.setPadding(0, ui.dp(4), 0, 0);
        change.setOnClickListener(v -> a.openTool("age"));
        ab.addView(change);
        body.addView(ab);

        LinearLayout cc = ui.box("Can chi");
        cc.addView(kv(ui, "Ngày", i.canChiDay));
        cc.addView(kv(ui, "Tháng", i.canChiMonth));
        cc.addView(kv(ui, "Năm", i.canChiYear));
        cc.addView(kv(ui, "Tuổi xung", i.xung()));
        body.addView(cc);

        LinearLayout gb = ui.box("Giờ hoàng đạo");
        Ui.Flow gf = ui.flow();
        for (String g : i.gioTotChips()) gf.addView(ui.chip(g, Ui.GOOD_BG, Ui.GOOD));
        gb.addView(gf);
        body.addView(gb);

        LinearLayout tb = ui.box(null);
        tb.addView(a.tetCard(), ui.marginTop(10));
        body.addView(tb);

        List<Holidays.Occurrence> near = Holidays.upcoming(today, a.allEvents(), 1);
        if (!near.isEmpty()) {
            Holidays.Occurrence o = near.get(0);
            LinearLayout nb = ui.box("Sắp tới gần nhất");
            LinearLayout card = ui.h();
            card.setBackground(Ui.round(Ui.RED, ui.dp(18)));
            card.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
            LinearLayout l = ui.v();
            l.addView(ui.bold(o.event.name, 16, Color.WHITE));
            DayInfo oi = DayInfo.of(o.jd);
            l.addView(ui.tv(oi.dateText() + (o.event.lunar ? " · âm " + oi.lunarText() : ""), 12, 0xD9FFFFFF));
            card.addView(l, Ui.weight(1));
            LinearLayout r = ui.v();
            r.setGravity(Gravity.END);
            r.addView(a.serifBig(String.valueOf(o.jd - today), 44, Color.WHITE));
            r.addView(ui.tv("ngày nữa", 12, 0xD9FFFFFF));
            card.addView(r);
            nb.addView(card);
            body.addView(nb);
        }
    }

    static final int TEAMS = 0xFF5B5FC7;

    /** Một cuộc họp: giờ bắt đầu, kết thúc, tên, nơi họp; nút Vào họp nếu có link Teams. */
    static LinearLayout meetingRow(MainActivity a, DeviceCalendar.Ev e) {
        Ui ui = a.ui;
        LinearLayout r = ui.h();
        r.setPadding(0, ui.dp(7), 0, ui.dp(7));
        LinearLayout t = ui.v();
        t.addView(ui.bold(e.timeText(), 14, Ui.INK));
        t.addView(ui.tv(e.endText(), 12, Ui.MUTED));
        r.addView(t, new LinearLayout.LayoutParams(ui.dp(56), LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout n = ui.v();
        n.addView(ui.tv(e.title, 14, Ui.INK));
        String where = e.teams ? "Microsoft Teams" : (e.location == null || e.location.isEmpty() ? e.source : e.location);
        n.addView(ui.tv(where + (e.teams ? "" : ""), 12, e.teams ? TEAMS : Ui.MUTED));
        r.addView(n, Ui.weight(1));
        if (e.joinUrl != null) {
            android.widget.Button join = ui.button("Vào họp", true);
            join.setBackground(Ui.round(TEAMS, ui.dp(12)));
            join.setOnClickListener(v -> {
                try { a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(e.joinUrl))); }
                catch (Exception ex) { android.widget.Toast.makeText(a, "Chưa cài Microsoft Teams", android.widget.Toast.LENGTH_SHORT).show(); }
            });
            r.addView(join);
        }
        return r;
    }

    static LinearLayout kv(Ui ui, String k, String v) {
        LinearLayout r = ui.h();
        r.setPadding(0, ui.dp(2), 0, ui.dp(2));
        TextView kt = ui.bold(k, 14, Ui.MUTED);
        r.addView(kt, new LinearLayout.LayoutParams(ui.dp(90), LinearLayout.LayoutParams.WRAP_CONTENT));
        r.addView(ui.tv(v, 14, Ui.INK));
        return r;
    }

    static LinearLayout.LayoutParams wrapTop(Ui ui, int top) {
        LinearLayout.LayoutParams p = Ui.wrap(); p.topMargin = ui.dp(top); return p;
    }

    static List<String> names(List<Holidays.Event> l) {
        List<String> s = new ArrayList<>();
        for (Holidays.Event e : l) s.add(e.name);
        return s;
    }
}
