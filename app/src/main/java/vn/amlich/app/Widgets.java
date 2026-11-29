package vn.amlich.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Dựng nội dung cho 6 loại widget. */
final class Widgets {
    static final int LARGE = 0, DAY = 1, COUNT = 2, MOON = 3, SLOGAN = 4, FULL = 5, COUNT_KINDS = 6;
        static final Class<?>[] PROVIDERS = {LargeWidget.class, DayWidget.class, TetWidget.class, MoonWidget.class, SloganWidget.class, FullWidget.class};
    static final String[] NAMES = {"Lịch tháng", "Hôm nay", "Đếm ngược", "Tuần trăng", "Slogan", "Toàn màn hình"};
    static final String[] SIZES = {"4 × 5", "4 × 2", "2 × 2", "2 × 2", "4 × 1", "4 × 6"};
    static final String[] DESC = {"Lịch tháng có ngày âm, sự kiện, giờ tốt, slogan", "Lời chào, ngày dương âm, can chi, đếm ngày tới Tết",
            "Đếm ngược tới ngày bạn chọn: Tết, rằm, ngày lễ, sinh nhật…", "Pha trăng hôm nay, phần trăm sáng", "Ngày dương, âm và câu slogan",
            "Cả một trang màn hình: đồng hồ, ngày âm dương, đếm ngược, lịch tháng, sự kiện, giờ tốt"};
    static final int[] W = {4, 4, 2, 2, 4, 4};
    static final int[] PREVIEW_H = {380, 140, 150, 150, 64, 600};
    /** Phần chiều cao (dp) dành cho chữ, phần còn lại là ảnh lịch tháng. */
    static final int[] RESERVED_H = {150, 0, 0, 0, 0, 330};
    static final int[] LIGHT = {R.layout.w_large, R.layout.w_day, R.layout.w_tet, R.layout.w_moon, R.layout.w_slogan, R.layout.w_full};
    static final int[] DARK = {R.layout.w_large_dark, R.layout.w_day_dark, R.layout.w_tet_dark, R.layout.w_moon_dark, R.layout.w_slogan_dark, R.layout.w_full_dark};

    static int kindOf(Context c, int id) {
        AppWidgetProviderInfo info = AppWidgetManager.getInstance(c).getAppWidgetInfo(id);
        if (info != null) for (int k = 0; k < COUNT_KINDS; k++) if (info.provider.getClassName().equals(PROVIDERS[k].getName())) return k;
        return LARGE;
    }

    static List<Integer> allIds(Context c) {
        List<Integer> l = new ArrayList<>();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class<?> p : PROVIDERS) for (int id : m.getAppWidgetIds(new ComponentName(c, p))) l.add(id);
        return l;
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int k = 0; k < COUNT_KINDS; k++) {
            for (int id : m.getAppWidgetIds(new ComponentName(c, PROVIDERS[k]))) update(c, m, id, k);
        }
    }

    static void update(Context c, AppWidgetManager m, int id, int kind) {
        try {
            m.updateAppWidget(id, build(c, id, kind, Prefs.widgetStyle(c, id), m.getAppWidgetOptions(id)));
        } catch (Exception ignored) {}
    }

    static PendingIntent open(Context c, int kind) {
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int tab = kind == LARGE ? MainActivity.TAB_CAL : kind == COUNT ? MainActivity.TAB_HOLI : kind == MOON ? MainActivity.TAB_TOOLS : MainActivity.TAB_TODAY;
        i.putExtra(MainActivity.EXTRA_TAB, tab);
        if (kind == MOON) i.putExtra(MainActivity.EXTRA_TOOL, "moon");
        return PendingIntent.getActivity(c, 100 + kind, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static float bmpDensity(Context c) { return Math.min(c.getResources().getDisplayMetrics().density, 2.5f); }

    static RemoteViews build(Context c, int id, int kind, Prefs.Style st, Bundle opt) {
        RemoteViews v = new RemoteViews(c.getPackageName(), st.dark ? DARK[kind] : LIGHT[kind]);
        v.setInt(R.id.bg, "setColorFilter", 0xFF000000 | st.bg);
        v.setInt(R.id.bg, "setImageAlpha", Math.round(st.alpha * 2.55f));
        v.setOnClickPendingIntent(R.id.root, open(c, kind));

        int t = DayInfo.todayJd();
        DayInfo i = DayInfo.of(t);
        int birth = Prefs.birth(c);
        String age = DayInfo.CHI[DayInfo.age(birth).chi];
        String slogan = "“ " + Slogans.forDay(t, Prefs.slogan(c));
        float dens = bmpDensity(c);
        int tet = Holidays.nextTet(t);
        String hd = i.hoangDao ? "✓ Hoàng đạo" : "✕ Hắc đạo";

        switch (kind) {
            case LARGE:
            case FULL: {
                v.setTextViewText(R.id.greet, Slogans.greeting());
                v.setTextViewText(R.id.month, "W" + i.isoWeek() + " · T" + i.month + "/" + i.year);
                v.setTextViewText(R.id.big, String.valueOf(i.day));
                v.setTextViewText(R.id.wd, DayInfo.WEEKDAY[i.weekday]);
                v.setTextViewText(R.id.l1, "Âm lịch " + i.lunarText() + " · " + i.canChiYear);
                v.setTextViewText(R.id.l2, kind == FULL ? "Ngày " + i.canChiDay + " · tháng " + i.canChiMonth : hd + " · Tuổi " + age + ": " + i.rate(birth).label);
                int wDp = opt != null ? opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) : 0;
                int hDp = opt != null ? opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) : 0;
                if (wDp <= 0) wDp = 300;
                if (hDp <= 0) hDp = PREVIEW_H[kind];
                int calW = Math.max(160, wDp - 24), calH = Math.max(110, Math.min(hDp - RESERVED_H[kind], (int) (calW * 1.05f)));
                v.setImageViewBitmap(R.id.moon, MoonDrawer.bitmap((int) ((kind == FULL ? 44 : 16) * dens), i.moon().angle, kind == FULL));
                Bitmap b = Bitmap.createBitmap((int) (calW * dens), (int) (calH * dens), Bitmap.Config.ARGB_8888);
                List<Holidays.Event> all = Holidays.all(Prefs.mine(c));
                int from = LunarCalendar.jdFromDate(1, i.month, i.year), to = from + Holidays.daysInMonth(i.month, i.year) - 1;
                Set<Integer> ev = new HashSet<>();
                for (int j = from; j <= to; j++) if (!Holidays.on(j, all).isEmpty()) ev.add(j);
                Set<Integer> dv = new HashSet<>();
                List<DeviceCalendar.Ev> devs = device(c, from, Math.max(to, t + 30));
                for (DeviceCalendar.Ev e : devs) if (e.jd <= to) dv.add(e.jd);
                new CalendarDrawer(i.year, i.month).draw(new Canvas(b), b.getWidth(), b.getHeight(), t, -1,
                        st.dark ? CalendarDrawer.darkOnLight() : CalendarDrawer.lightOnDark(), ev, dv);
                v.setImageViewBitmap(R.id.cal, b);
                // 3 sự kiện gần nhất (lễ + của tôi + Google/Outlook), mỗi dòng một sự kiện
                List<long[]> merged = new ArrayList<>();
                List<String> names = new ArrayList<>();
                for (Holidays.Occurrence o : Holidays.upcoming(t, all, 3)) { merged.add(new long[]{o.jd, names.size()}); names.add(o.event.name); }
                for (DeviceCalendar.Ev e : devs) if (e.jd >= t) { merged.add(new long[]{e.jd, names.size()}); names.add(e.title); }
                Collections.sort(merged, (x, y) -> Long.compare(x[0], y[0]));
                int[] rows = {R.id.e1, R.id.e2, R.id.e3};
                for (int k = 0; k < 3; k++) {
                    if (k < merged.size()) {
                        v.setTextViewText(rows[k], "• " + DayInfo.dateText((int) merged.get(k)[0]).substring(0, 5) + "  " + names.get((int) merged.get(k)[1]));
                        v.setViewVisibility(rows[k], View.VISIBLE);
                    } else v.setViewVisibility(rows[k], View.GONE);
                }
                v.setTextViewText(R.id.slogan, slogan);
                if (kind == LARGE) {
                    v.setTextViewText(R.id.gio, "GIỜ TỐT\n" + i.gioTotText(3, false) + "\n" + i.tiet);
                } else {
                    v.setTextViewText(R.id.info, hd + " · " + i.than + " · Trực " + i.truc + " · " + i.tiet + " · Tuổi " + age + ": " + i.rate(birth).label);
                    v.setTextViewText(R.id.gio, "Giờ tốt: " + i.gioTotText(6, true));
                    countdown(c, v, Prefs.countdown(c, id), t);
                }
                break;
            }
            case DAY:
                v.setTextViewText(R.id.greet, Slogans.greeting());
                v.setTextViewText(R.id.tiet, i.tiet);
                v.setTextViewText(R.id.big, String.valueOf(i.day));
                v.setTextViewText(R.id.wd, DayInfo.WEEKDAY[i.weekday]);
                v.setImageViewBitmap(R.id.moon, MoonDrawer.bitmap((int) (16 * dens), i.moon().angle, false));
                v.setTextViewText(R.id.l1, "Âm lịch " + i.lunarText() + " · " + i.canChiYear);
                v.setTextViewText(R.id.l2, hd + " · Tuổi " + age + ": " + i.rate(birth).label);
                v.setTextViewText(R.id.tetn, tet == t ? "🧧" : String.valueOf(tet - t));
                v.setTextViewText(R.id.tet, tet == t ? "Năm mới!" : "ngày tới Tết");
                v.setTextViewText(R.id.slogan, slogan);
                break;
            case COUNT:
                countdown(c, v, Prefs.countdown(c, id), t);
                break;
            case MOON: {
                DayInfo.Moon m = i.moon();
                v.setImageViewBitmap(R.id.moon, MoonDrawer.bitmap((int) (64 * dens), m.angle, true));
                v.setTextViewText(R.id.title, m.shortName());
                v.setTextViewText(R.id.info, "Sáng " + Math.round(m.illum * 100) + "% · âm " + i.lunar.day + "/" + i.lunar.month);
                break;
            }
            case SLOGAN:
                v.setTextViewText(R.id.d1, i.day + "/" + i.month);
                v.setTextViewText(R.id.d2, "ÂL " + i.lunar.day + "/" + i.lunar.month);
                v.setTextViewText(R.id.slogan, slogan);
                break;
        }
        return v;
    }

    /** Điền phần đếm ngược (dùng cho widget Đếm ngược và Toàn màn hình). */
    static void countdown(Context c, RemoteViews v, Countdown cd, int t) {
        int target = cd.targetJd(t);
        v.setTextViewText(R.id.title, cd.title(t));
        DayInfo ti = DayInfo.of(target);
        v.setTextViewText(R.id.date, ti.dateText() + " · âm " + ti.lunar.day + "/" + ti.lunar.month);
        if (target == t) {
            v.setTextViewText(R.id.label, "Hôm nay là");
            v.setTextViewText(R.id.days, "🎉");
            v.setViewVisibility(R.id.chrono, View.GONE);
        } else if (target < t) {
            v.setTextViewText(R.id.label, "Đã qua");
            v.setTextViewText(R.id.days, String.valueOf(t - target));
            v.setViewVisibility(R.id.chrono, View.GONE);
        } else {
            v.setTextViewText(R.id.label, "Đếm ngược");
            v.setTextViewText(R.id.days, String.valueOf(target - t - 1));
            Calendar mid = Calendar.getInstance();
            mid.add(Calendar.DAY_OF_MONTH, 1);
            mid.set(Calendar.HOUR_OF_DAY, 0); mid.set(Calendar.MINUTE, 0); mid.set(Calendar.SECOND, 0); mid.set(Calendar.MILLISECOND, 0);
            long left = mid.getTimeInMillis() - System.currentTimeMillis();
            v.setViewVisibility(R.id.chrono, View.VISIBLE);
            v.setChronometer(R.id.chrono, SystemClock.elapsedRealtime() + left, "ngày %s", true);
            v.setChronometerCountDown(R.id.chrono, true);
        }
    }

    static List<DeviceCalendar.Ev> device(Context c, int from, int to) {
        if (!Prefs.showDevice(c) || !DeviceCalendar.canRead(c)) return new ArrayList<>();
        return DeviceCalendar.events(c, from, to, Prefs.calIds(c));
    }
}
