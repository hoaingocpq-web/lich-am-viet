package vn.amlich.app;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** Nguồn ngày lễ: danh sách có sẵn trong app, hoặc lịch "Ngày lễ ở Việt Nam" của Google Lịch. */
final class EventSource {
    static final String GOOGLE_VN_URL = "https://calendar.google.com/calendar/render?cid=vi.vietnamese%23holiday%40group.v.calendar.google.com";
    private static List<Holidays.Event> cache;
    private static long cacheAt;
    private static int cacheKey;

    static List<Holidays.Event> all(Context c) {
        List<Holidays.Event> l = holidays(c);
        l.addAll(Prefs.mine(c));
        return l;
    }

    static boolean usingGoogle(Context c) {
        return Prefs.holidaySource(c) == 1 && DeviceCalendar.canRead(c) && DeviceCalendar.hasHolidayCalendar(c);
    }

    static synchronized List<Holidays.Event> holidays(Context c) {
        int key = Prefs.holidaySource(c) * 100000 + DayInfo.todayJd() % 100000;
        if (cache != null && key == cacheKey && System.currentTimeMillis() - cacheAt < 10 * 60_000L) return new ArrayList<>(cache);
        List<Holidays.Event> out = new ArrayList<>();
        if (Prefs.holidaySource(c) == 1 && DeviceCalendar.canRead(c)) {
            int t = DayInfo.todayJd();
            List<DeviceCalendar.Ev> g = DeviceCalendar.holidayEvents(c, t - 40, t + 420);
            if (!g.isEmpty()) {
                // Lịch Google không có ngày âm như mùng 1, rằm, giỗ: vẫn dùng lễ âm lịch tính sẵn
                for (Holidays.Event e : Holidays.BUILT_IN) if (e.lunar) out.add(e);
                java.util.Set<String> seen = new java.util.HashSet<>();
                for (DeviceCalendar.Ev ge : g) {
                    boolean dup = false;
                    for (Holidays.Event b : Holidays.BUILT_IN) if (b.lunar && b.matches(DayInfo.of(ge.jd))) { dup = true; break; }
                    if (dup || !seen.add(ge.jd + ge.title)) continue;
                    int[] d = LunarCalendar.jdToDate(ge.jd);
                    Holidays.Event e = new Holidays.Event(ge.title, d[0], d[1], false, false, "Theo Google Lịch");
                    e.year = d[2];
                    e.repeat = Holidays.REPEAT_ONCE;
                    out.add(e);
                }
            }
        }
        if (out.isEmpty()) out.addAll(Holidays.BUILT_IN);
        cache = new ArrayList<>(out);
        cacheAt = System.currentTimeMillis();
        cacheKey = key;
        return out;
    }

    static synchronized void invalidate() { cache = null; }
}
