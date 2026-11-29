package vn.amlich.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.AlarmClock;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Dựng nội dung cho 7 loại widget. */
final class Widgets {
    static final int LARGE = 0, DAY = 1, COUNT = 2, MOON = 3, SLOGAN = 4, FULL = 5, CLOCK = 6, COUNT_KINDS = 7;
    static final Class<?>[] PROVIDERS = {LargeWidget.class, DayWidget.class, TetWidget.class, MoonWidget.class, SloganWidget.class, FullWidget.class, ClockWidget.class};
    static final String[] NAMES = {"Lịch tháng", "Hôm nay", "Đếm ngược", "Tuần trăng", "Slogan", "Toàn màn hình", "Đồng hồ, thời tiết"};
    static final String[] SIZES = {"4 × 5", "4 × 2", "2 × 2", "2 × 2", "4 × 1", "4 × 6", "4 × 2"};
    static final String[] DESC = {"Lịch tháng kiểu vạn niên, ngày dương âm, sự kiện, lịch họp",
            "Lời chào, ngày dương âm, đếm ngày tới Tết", "Đếm ngược tới ngày bạn chọn: Tết, rằm, ngày lễ, sinh nhật…",
            "Pha trăng hôm nay, phần trăm sáng", "Ngày dương, âm và câu slogan",
            "Cả một trang: đồng hồ, ngày dương âm, đếm ngược, lịch tháng, lịch họp, giờ tốt",
            "Lời chào, đồng hồ lớn, ngày dương âm, hình trăng, thời tiết theo vị trí"};
    static final int[] W = {4, 4, 2, 2, 4, 4, 4};
    static final int[] PREVIEW_H = {400, 130, 150, 150, 64, 620, 170};
    /** Phần chiều cao (dp) dành cho chữ, phần còn lại là ảnh lịch tháng. */
    static final int[] RESERVED_H = {178, 0, 0, 0, 0, 412, 0};
    static final int[] LIGHT = {R.layout.w_large, R.layout.w_day, R.layout.w_tet, R.layout.w_moon, R.layout.w_slogan, R.layout.w_full, R.layout.w_clock};
    static final int[] DARK = {R.layout.w_large_dark, R.layout.w_day_dark, R.layout.w_tet_dark, R.layout.w_moon_dark, R.layout.w_slogan_dark, R.layout.w_full_dark, R.layout.w_clock_dark};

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

    /** Id của các widget thẻ đồng hồ và toàn màn hình (đổi nền khi nâng cấp). */
    static int[] clockAndFullIds(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] a = m.getAppWidgetIds(new ComponentName(c, ClockWidget.class)), b = m.getAppWidgetIds(new ComponentName(c, FullWidget.class));
        int[] r = new int[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    static boolean hasKind(Context c, int kind) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, PROVIDERS[kind])).length > 0;
    }

    static void updateAll(Context c) {
        EventSource.invalidate();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int k = 0; k < COUNT_KINDS; k++) {
            for (int id : m.getAppWidgetIds(new ComponentName(c, PROVIDERS[k]))) update(c, m, id, k);
        }
    }

    static void update(Context c, AppWidgetManager m, int id, int kind) {
        try {
            m.updateAppWidget(id, build(c, id, kind, Prefs.widgetStyle(c, id, kind), m.getAppWidgetOptions(id)));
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

    static PendingIntent openClock(Context c) {
        Intent i = new Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 99, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static float bmpDensity(Context c) { return Math.min(c.getResources().getDisplayMetrics().density, 2.5f); }

    // ---------- Chữ có màu ----------
    static int red(boolean dark) { return dark ? 0xFFC62828 : 0xFFFF6B5B; }

    /** "Dương lịch " + ngày (đỏ, đậm, to hơn) + phần đuôi. */
    static CharSequence redDate(String label, String date, String tail, boolean dark) {
        SpannableStringBuilder b = new SpannableStringBuilder(label);
        int s = b.length();
        b.append(date);
        b.setSpan(new ForegroundColorSpan(red(dark)), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setSpan(new StyleSpan(Typeface.BOLD), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setSpan(new RelativeSizeSpan(1.2f), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (tail != null) b.append(tail);
        return b;
    }

    /** Lời chào, tên người dùng màu cam. */
    static CharSequence greet(Context c) {
        String g = Slogans.greeting(), n = Prefs.name(c).trim();
        SpannableStringBuilder b = new SpannableStringBuilder(g);
        if (!n.isEmpty()) {
            b.append(", ");
            int s = b.length();
            b.append(n);
            b.setSpan(new ForegroundColorSpan(0xFFFF7A1A), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return b;
    }

    static String dmy(DayInfo i) { return DayInfo.pad(i.day) + "/" + DayInfo.pad(i.month) + "/" + i.year; }
    static String lunarDmy(DayInfo i) { return DayInfo.pad(i.lunar.day) + "/" + DayInfo.pad(i.lunar.month) + "/" + i.lunar.year; }

    static RemoteViews build(Context c, int id, int kind, Prefs.Style st, Bundle opt) {
        RemoteViews v = new RemoteViews(c.getPackageName(), st.dark ? DARK[kind] : LIGHT[kind]);
        if (st.isClear()) v.setImageViewResource(R.id.bg, R.drawable.widget_bg_clear);
        else if (st.isGlass()) v.setImageViewResource(R.id.bg, R.drawable.widget_bg_glass);
        else v.setInt(R.id.bg, "setColorFilter", 0xFF000000 | st.bg);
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
                v.setTextViewText(R.id.greet, greet(c));
                v.setTextViewText(R.id.month, kind == FULL ? "Tuần " + i.isoWeek() : "W" + i.isoWeek() + " · T" + i.month + "/" + i.year);
                v.setTextViewText(R.id.wd, DayInfo.WEEKDAY[i.weekday]);
                v.setTextViewText(R.id.l1, redDate(kind == FULL ? "Dương lịch\n" : "Dương lịch ", dmy(i), null, st.dark));
                v.setTextViewText(R.id.l2, redDate(kind == FULL ? "Âm lịch\n" : "Âm lịch ", lunarDmy(i), kind == FULL ? null : " · " + i.canChiYear, st.dark));
                v.setImageViewBitmap(R.id.moon, MoonDrawer.bitmap((int) ((kind == FULL ? 40 : 18) * dens), i.moon().angle, kind == FULL));
                int wDp = opt != null ? opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) : 0;
                int hDp = opt != null ? opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) : 0;
                if (wDp <= 0) wDp = 300;
                if (hDp <= 0) hDp = PREVIEW_H[kind];
                int calW = Math.max(160, wDp - (kind == FULL ? 28 : 24)), calH = Math.max(120, hDp - RESERVED_H[kind]);
                List<Holidays.Event> all = EventSource.all(c);
                int from = LunarCalendar.jdFromDate(1, i.month, i.year), to = from + Holidays.daysInMonth(i.month, i.year) - 1;
                List<DeviceCalendar.Ev> devs = device(c, Math.min(from, t), Math.max(to, t + 30));
                v.setImageViewBitmap(R.id.cal, calendarBitmap(c, i, t, calW, calH, dens, st, all, devs, from, to));
                List<String> lines = eventLines(t, all, devs, 3);
                int[] rows = {R.id.e1, R.id.e2, R.id.e3};
                for (int k = 0; k < 3; k++) {
                    if (k < lines.size()) { v.setTextViewText(rows[k], lines.get(k)); v.setViewVisibility(rows[k], View.VISIBLE); }
                    else v.setViewVisibility(rows[k], View.GONE);
                }
                v.setTextViewText(R.id.slogan, slogan);
                if (kind == LARGE) {
                    v.setTextViewText(R.id.gio, "GIỜ TỐT\n" + i.gioTotText(3, false) + "\n" + i.tiet);
                } else {
                    v.setTextViewText(R.id.info, "Năm " + i.canChiYear + " · " + hd + " · " + i.than + " · Trực " + i.truc + " · " + i.tiet + " · Tuổi " + age + ": " + i.rate(birth).label);
                    v.setTextViewText(R.id.gio, "Giờ tốt: " + i.gioTotText(6, true));
                    countdown(c, v, Prefs.countdown(c, id), t);
                }
                break;
            }
            case DAY:
                v.setTextViewText(R.id.greet, greet(c));
                v.setTextViewText(R.id.wd, DayInfo.WEEKDAY[i.weekday]);
                v.setImageViewBitmap(R.id.moon, MoonDrawer.bitmap((int) (18 * dens), i.moon().angle, false));
                v.setTextViewText(R.id.l1, redDate("Dương lịch ", dmy(i), null, st.dark));
                v.setTextViewText(R.id.l2, redDate("Âm lịch ", lunarDmy(i), " · " + i.canChiYear, st.dark));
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
            case CLOCK: {
                clockCountdown(v, Prefs.countdown(c, id), t, st.dark);
                v.setTextViewText(R.id.date, dmy(i));
                v.setTextViewText(R.id.wd, DayInfo.WEEKDAY[i.weekday].toUpperCase());
                v.setImageViewBitmap(R.id.moon, MoonDrawer.bitmap((int) (20 * dens), i.moon().angle, true));
                v.setTextViewText(R.id.lunar, "ÂL " + lunarDmy(i));
                v.setOnClickPendingIntent(R.id.clockArea, openClock(c));
                boolean calMode = Prefs.clockMode(c, id) == 0;
                v.setViewVisibility(R.id.mcal, calMode ? View.VISIBLE : View.GONE);
                v.setViewVisibility(R.id.wbox, calMode ? View.GONE : View.VISIBLE);
                v.setViewVisibility(R.id.refresh, calMode ? View.GONE : View.VISIBLE);
                if (calMode) {
                    int wDp = opt != null ? opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) : 0;
                    int hDp = opt != null ? opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) : 0;
                    if (wDp <= 0) wDp = 320;
                    if (hDp <= 0) hDp = PREVIEW_H[CLOCK];
                    int mw = Math.max(120, (int) (wDp * 0.58f) - 19), mh = Math.max(90, hDp - 52);
                    Bitmap mb = Bitmap.createBitmap((int) (mw * dens), (int) (mh * dens), Bitmap.Config.ARGB_8888);
                    int from = LunarCalendar.jdFromDate(1, i.month, i.year), to = from + Holidays.daysInMonth(i.month, i.year) - 1;
                    Set<Integer> off = new HashSet<>();
                    Map<Integer, String> names = CalendarDrawer.names(from, to, EventSource.all(c), off);
                    new CalendarDrawer(i.year, i.month).drawMini(new Canvas(mb), mb.getWidth(), mb.getHeight(), t, names.keySet(), off, !st.dark);
                    v.setImageViewBitmap(R.id.mcal, mb);
                    break;
                }
                Weather.Data w = Weather.load(c);
                v.setTextViewText(R.id.refresh, "⟳ " + (w.at > 0 ? new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date(w.at)) : "Cập nhật"));
                v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getActivity(c, 98,
                        new Intent(c, RefreshActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                if (w.ok) {
                    v.setTextViewText(R.id.place, "📍 " + w.place);
                    v.setTextViewText(R.id.lohi, w.lo + "°/" + w.hi + "°");
                    v.setTextViewText(R.id.wicon, Weather.icon(w.code));
                    v.setTextViewText(R.id.temp, w.temp + "°");
                    v.setTextViewText(R.id.wdesc, Weather.desc(w.code));
                    String[] wd = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
                    v.setTextViewText(R.id.fc, wd[(i.weekday + 1) % 7] + " " + Weather.icon(w.fCode[0]) + " " + w.fLo[0] + "°/" + w.fHi[0] + "°   "
                            + wd[(i.weekday + 2) % 7] + " " + Weather.icon(w.fCode[1]) + " " + w.fLo[1] + "°/" + w.fHi[1] + "°");
                } else {
                    v.setTextViewText(R.id.place, "📍 Thời tiết");
                    v.setTextViewText(R.id.lohi, "");
                    v.setTextViewText(R.id.wicon, "🌤️");
                    v.setTextViewText(R.id.temp, "--°");
                    v.setTextViewText(R.id.wdesc, "");
                    v.setTextViewText(R.id.fc, "Mở app, bật Vị trí để xem");
                }
                SpannableStringBuilder b = new SpannableStringBuilder(i.canChiYear + " · ");
                if (tet == t) b.append("Chúc mừng năm mới!");
                else {
                    b.append("Tết còn ");
                    int s = b.length();
                    b.append(String.valueOf(tet - t));
                    b.setSpan(new ForegroundColorSpan(red(st.dark)), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    b.setSpan(new StyleSpan(Typeface.BOLD), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    b.append(" ngày");
                }
                v.setTextViewText(R.id.tetline, b);
                break;
            }
        }
        return v;
    }

    /** Ảnh lịch tháng: kiểu thẻ vạn niên (mặc định) hoặc chữ trên nền trong suốt. */
    static Bitmap calendarBitmap(Context c, DayInfo i, int t, int calW, int calH, float dens, Prefs.Style st,
                                 List<Holidays.Event> all, List<DeviceCalendar.Ev> devs, int from, int to) {
        Bitmap b = Bitmap.createBitmap((int) (calW * dens), (int) (calH * dens), Bitmap.Config.ARGB_8888);
        Set<Integer> ev = new HashSet<>(), dv = new HashSet<>(), off = new HashSet<>();
        Map<Integer, String> names = CalendarDrawer.names(from, to, all, off);
        ev.addAll(names.keySet());
        for (DeviceCalendar.Ev e : devs) if (e.jd >= from && e.jd <= to) dv.add(e.jd);
        CalendarDrawer d = new CalendarDrawer(i.year, i.month);
        if (Prefs.calCard(c)) d.drawCard(new Canvas(b), b.getWidth(), b.getHeight(), t, -1, ev, dv, names, off, !st.dark);
        else d.draw(new Canvas(b), b.getWidth(), b.getHeight(), t, -1, st.dark ? CalendarDrawer.darkOnLight() : CalendarDrawer.lightOnDark(), ev, dv);
        return b;
    }

    /** Dòng đếm ngược trên thẻ 4x2: "⏳ Tết Đinh Mùi còn 68 ngày 10:41:22". */
    static void clockCountdown(RemoteViews v, Countdown cd, int t, boolean dark) {
        int target = cd.targetJd(t);
        SpannableStringBuilder b = new SpannableStringBuilder("⏳ ");
        int s = b.length();
        b.append(cd.title(t));
        b.setSpan(new ForegroundColorSpan(dark ? 0xFFD23A2E : 0xFFFFB3A6), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (target > t) {
            b.append(" còn");
            v.setTextViewText(R.id.cdDays, String.valueOf(target - t - 1));
            v.setViewVisibility(R.id.cdDays, View.VISIBLE);
            v.setViewVisibility(R.id.cdUnit, View.VISIBLE);
            Calendar mid = Calendar.getInstance();
            mid.add(Calendar.DAY_OF_MONTH, 1);
            mid.set(Calendar.HOUR_OF_DAY, 0); mid.set(Calendar.MINUTE, 0); mid.set(Calendar.SECOND, 0); mid.set(Calendar.MILLISECOND, 0);
            v.setChronometer(R.id.cdChrono, SystemClock.elapsedRealtime() + (mid.getTimeInMillis() - System.currentTimeMillis()), "%s", true);
            v.setChronometerCountDown(R.id.cdChrono, true);
            v.setViewVisibility(R.id.cdChrono, View.VISIBLE);
        } else {
            b.insert(2, target == t ? "Hôm nay: " : "Đã qua: ");
            if (target == t) b.append(" 🎉");
            v.setViewVisibility(R.id.cdDays, View.GONE);
            v.setViewVisibility(R.id.cdUnit, View.GONE);
            v.setViewVisibility(R.id.cdChrono, View.GONE);
        }
        v.setTextViewText(R.id.greet, b);
    }

    /** Dòng sự kiện: cuộc họp hôm nay, ngày mai (có giờ) trước, rồi ngày lễ và sự kiện. */
    static List<String> eventLines(int t, List<Holidays.Event> all, List<DeviceCalendar.Ev> devs, int n) {
        List<String> out = new ArrayList<>();
        for (DeviceCalendar.Ev e : devs) {
            if (out.size() >= n) break;
            if (e.allDay || (e.jd != t && e.jd != t + 1)) continue;
            if (e.jd == t && e.end < System.currentTimeMillis()) continue;
            out.add("• " + (e.jd == t ? "Hôm nay " : "Mai ") + e.timeText() + "  " + e.title + (e.teams ? " · Teams" : ""));
        }
        List<long[]> rest = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Holidays.Occurrence o : Holidays.upcoming(t, all, n)) { rest.add(new long[]{o.jd, names.size()}); names.add(o.event.name); }
        for (DeviceCalendar.Ev e : devs) if (e.allDay && e.jd >= t) { rest.add(new long[]{e.jd, names.size()}); names.add(e.title); }
        java.util.Collections.sort(rest, (x, y) -> Long.compare(x[0], y[0]));
        for (long[] r : rest) {
            if (out.size() >= n) break;
            out.add("• " + DayInfo.dateText((int) r[0]).substring(0, 5) + "  " + names.get((int) r[1]));
        }
        return out;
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
