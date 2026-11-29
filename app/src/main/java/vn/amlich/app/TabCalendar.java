package vn.amlich.app;

import android.content.Context;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TabCalendar {
    static void build(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        int today = DayInfo.todayJd();
        final int y = a.viewY, m = a.viewM;

        LinearLayout head = ui.h();
        TextView prev = navBtn(ui, "‹"), next = navBtn(ui, "›");
        prev.setContentDescription("Tháng trước");
        next.setContentDescription("Tháng sau");
        TextView title = a.serifBig("Tháng " + m + "/" + y, 20, Ui.INK);
        title.setGravity(Gravity.CENTER);
        head.addView(prev);
        head.addView(title, Ui.weight(1));
        head.addView(next);
        body.addView(head);
        prev.setOnClickListener(v -> shift(a, -1));
        next.setOnClickListener(v -> shift(a, 1));

        DayInfo first = DayInfo.of(LunarCalendar.jdFromDate(1, m, y));
        TextView sub = ui.tv("Âm lịch: tháng " + first.lunar.month + (first.lunar.leap ? " nhuận" : "") + " năm " + DayInfo.yearName(first.lunar.year)
                + "\nChữ đỏ dưới ô: ngày lễ, sự kiện. Chạm một ngày để xem chi tiết.", 12, Ui.MUTED);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, ui.dp(4), 0, ui.dp(6));
        body.addView(sub);

        int from = LunarCalendar.jdFromDate(1, m, y), to = from + Holidays.daysInMonth(m, y) - 1;
        List<Holidays.Event> all = a.allEvents();
        Set<Integer> evDays = a.eventDays(from, to, all);
        List<DeviceCalendar.Ev> dev = a.deviceEvents(from, to);
        Set<Integer> devDays = new HashSet<>();
        for (DeviceCalendar.Ev e : dev) devDays.add(e.jd);

        Set<Integer> off = new HashSet<>();
        java.util.Map<Integer, String> names = CalendarDrawer.names(from, to, all, off);
        MonthView mv = new MonthView(a, y, m, today, a.selJd > 0 ? a.selJd : today, evDays, devDays);
        mv.names = names; mv.off = off;
        mv.onPick = jd -> { a.selJd = jd; a.show(MainActivity.TAB_TODAY); };
        mv.onSwipe = dir -> shift(a, dir);
        body.addView(mv, Ui.match());

        if (y != DayInfo.of(today).year || m != DayInfo.of(today).month) {
            android.widget.Button back = ui.button("Về tháng này", false);
            back.setOnClickListener(v -> { DayInfo t = DayInfo.of(today); a.viewY = t.year; a.viewM = t.month; a.show(MainActivity.TAB_CAL); });
            body.addView(back, TabToday.wrapTop(ui, 6));
        }

        LinearLayout box = ui.box("Trong tháng");
        List<Object[]> rows = new ArrayList<>();
        for (int j = from; j <= to; j++) {
            for (Holidays.Event e : Holidays.on(j, all)) rows.add(new Object[]{j, e.name, e.lunar ? "Âm " + DayInfo.of(j).lunarText() : "Dương lịch", e.kind == Holidays.KIND_MINE ? Ui.JADE : Ui.RED, e.dayOff});
            for (DeviceCalendar.Ev e : dev) if (e.jd == j) rows.add(new Object[]{j, e.title, e.source, Ui.BLUE, false});
        }
        if (rows.isEmpty()) box.addView(ui.tv("Không có ngày lễ", 14, Ui.MUTED));
        for (Object[] r : rows) {
            int j = (Integer) r[0];
            String sub2 = r[2] + ((Boolean) r[4] ? " · nghỉ lễ" : "");
            LinearLayout row = ui.row((String) r[1], sub2, DayInfo.dateText(j).substring(0, 5), (Integer) r[3]);
            row.setOnClickListener(v -> { a.selJd = j; a.show(MainActivity.TAB_TODAY); });
            box.addView(row);
        }
        body.addView(box);
    }

    static TextView navBtn(Ui ui, String s) {
        TextView t = ui.bold(s, 22, Ui.INK);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ui.roundStroke(Ui.PAPER2, Ui.BORDER, 10));
        t.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(44), ui.dp(40)));
        return t;
    }

    static void shift(MainActivity a, int dir) {
        a.viewM += dir;
        if (a.viewM < 1) { a.viewM = 12; a.viewY--; }
        if (a.viewM > 12) { a.viewM = 1; a.viewY++; }
        a.show(MainActivity.TAB_CAL);
    }

    interface Pick { void on(int jd); }
    interface Swipe { void on(int dir); }

    /** Lịch tháng chạm được, vuốt ngang để đổi tháng. */
    static final class MonthView extends View {
        final CalendarDrawer drawer; final int today, sel; final Set<Integer> ev, dev;
        final CalendarDrawer.Style style = CalendarDrawer.darkOnLight();
        Pick onPick; Swipe onSwipe;
        java.util.Map<Integer, String> names; Set<Integer> off;
        float downX, downY;

        MonthView(Context c, int y, int m, int today, int sel, Set<Integer> ev, Set<Integer> dev) {
            super(c);
            drawer = new CalendarDrawer(y, m);
            this.today = today; this.sel = sel; this.ev = ev; this.dev = dev;
            style.today = Ui.RED; style.text = Ui.INK; style.muted = Ui.MUTED;
            setContentDescription("Lịch tháng " + m + "/" + y);
        }

        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            float cell = width / 7f;
            setMeasuredDimension(width, (int) ((cell * 1.18f * drawer.rows + width * 0.06f) / 0.85f));
        }

        @Override protected void onDraw(Canvas c) {
            drawer.drawCard(c, getWidth(), getHeight(), today, sel, ev, dev, names, off, false);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: downX = e.getX(); downY = e.getY(); return true;
                case MotionEvent.ACTION_UP:
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    float th = 60 * getResources().getDisplayMetrics().density;
                    if (Math.abs(dx) > th && Math.abs(dx) > Math.abs(dy)) { if (onSwipe != null) onSwipe.on(dx < 0 ? 1 : -1); return true; }
                    int jd = drawer.hitCard(e.getX(), e.getY(), getWidth(), getHeight());
                    if (jd > 0 && onPick != null) { performClick(); onPick.on(jd); }
                    return true;
            }
            return super.onTouchEvent(e);
        }

        @Override public boolean performClick() { return super.performClick(); }
    }
}
