package vn.amlich.app;

import org.json.JSONException;
import org.json.JSONObject;

/** Mục tiêu đếm ngược: Tết, mùng 1/rằm tới, một ngày lễ, sự kiện riêng hoặc ngày tự chọn. */
final class Countdown {
    static final String TET = "tet", CUNG = "cung";
    String special;          // TET, CUNG hoặc null
    Holidays.Event ev;       // khi special == null

    static Countdown tet() { Countdown c = new Countdown(); c.special = TET; return c; }
    static Countdown cung() { Countdown c = new Countdown(); c.special = CUNG; return c; }
    static Countdown of(Holidays.Event e) { Countdown c = new Countdown(); c.ev = e; return c; }

    boolean isTet() { return TET.equals(special); }

    /** Ngày đích (có thể nhỏ hơn hôm nay nếu là ngày một lần đã qua). */
    int targetJd(int today) {
        if (isTet()) return Holidays.nextTet(today);
        if (CUNG.equals(special)) return Holidays.upcoming(today, Holidays.CUNG, 1).get(0).jd;
        if (ev == null) return Holidays.nextTet(today);
        if (ev.repeat == Holidays.REPEAT_ONCE) {
            if (ev.lunar) {
                int j = LunarCalendar.lunarToJd(Math.min(ev.day, 30), ev.month, ev.year, false);
                if (j > 0 && LunarCalendar.fromJd(j).day != ev.day) j = LunarCalendar.lunarToJd(29, ev.month, ev.year, false);
                return j > 0 ? j : today;
            }
            int d = Math.min(ev.day, Holidays.daysInMonth(ev.month, ev.year));
            return LunarCalendar.jdFromDate(d, ev.month, ev.year);
        }
        int j = Holidays.next(ev, today, 800);
        return j < 0 ? today : j;
    }

    String title(int today) {
        int t = targetJd(today);
        DayInfo i = DayInfo.of(t);
        if (isTet()) return "Tết " + i.canChiYear;
        if (CUNG.equals(special)) return (i.lunar.day == 1 ? "Mùng 1" : "Rằm") + " tháng " + i.lunar.month;
        return ev == null ? "Tết" : ev.name;
    }

    /** Dòng phụ: thứ, ngày dương, ngày âm. */
    String sub(int today) {
        DayInfo i = DayInfo.of(targetJd(today));
        return DayInfo.WEEKDAY[i.weekday] + ", " + i.dateText() + " · âm " + i.lunarText();
    }

    String toJson() {
        JSONObject o = new JSONObject();
        try {
            if (special != null) o.put("s", special);
            if (ev != null) {
                o.put("n", ev.name); o.put("d", ev.day); o.put("m", ev.month); o.put("y", ev.year);
                o.put("l", ev.lunar); o.put("r", ev.repeat);
            }
        } catch (JSONException ignored) {}
        return o.toString();
    }

    static Countdown fromJson(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            JSONObject o = new JSONObject(s);
            Countdown c = new Countdown();
            c.special = o.optString("s", null);
            if (c.special == null && o.has("n")) {
                Holidays.Event e = new Holidays.Event();
                e.name = o.optString("n"); e.day = o.optInt("d", 1); e.month = o.optInt("m", 1); e.year = o.optInt("y");
                e.lunar = o.optBoolean("l"); e.repeat = o.optInt("r"); e.kind = Holidays.KIND_MINE;
                c.ev = e;
            }
            return c.special == null && c.ev == null ? null : c;
        } catch (JSONException e) { return null; }
    }
}
