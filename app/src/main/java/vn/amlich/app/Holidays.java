package vn.amlich.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ngày lễ tết, ngày tế lễ, sự kiện riêng và tìm ngày tốt. */
public final class Holidays {
    public static final int REPEAT_YEAR = 0, REPEAT_MONTH = 1, REPEAT_ONCE = 2;
    public static final int KIND_LE = 0, KIND_CUNG = 1, KIND_MINE = 2;

    public static final class Event {
        public String name, note = "";
        public int day, month, year;
        public boolean lunar, dayOff;
        public int repeat = REPEAT_YEAR, kind = KIND_LE;

        public Event(String name, int day, int month, boolean lunar, boolean off, String note) {
            this.name = name; this.day = day; this.month = month; this.lunar = lunar; this.dayOff = off; this.note = note;
        }
        public Event() {}

        public boolean matches(DayInfo i) {
            if (lunar) {
                LunarCalendar.Lunar L = i.lunar;
                boolean okDay = L.day == day || (day == 30 && i.monthLen == 29 && L.day == 29);
                if (!okDay) return false;
                if (repeat == REPEAT_MONTH) return true;
                if (L.leap) return false;
                return L.month == month && (repeat != REPEAT_ONCE || L.year == year);
            }
            int dim = daysInMonth(i.month, i.year);
            boolean okDay = i.day == day || (day > dim && i.day == dim);
            if (!okDay) return false;
            if (repeat == REPEAT_MONTH) return true;
            return i.month == month && (repeat != REPEAT_ONCE || i.year == year);
        }

        public String describe() {
            String cal = lunar ? "Âm" : "Dương";
            if (repeat == REPEAT_MONTH) return cal + " ngày " + day + " hằng tháng";
            if (repeat == REPEAT_ONCE) return cal + " " + day + "/" + month + "/" + year;
            return cal + " " + day + "/" + month + " hằng năm";
        }

        JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("n", name); o.put("d", day); o.put("m", month); o.put("y", year);
            o.put("l", lunar); o.put("r", repeat);
            return o;
        }
        static Event fromJson(JSONObject o) {
            Event e = new Event();
            e.name = o.optString("n"); e.day = o.optInt("d", 1); e.month = o.optInt("m", 1); e.year = o.optInt("y");
            e.lunar = o.optBoolean("l"); e.repeat = o.optInt("r"); e.kind = KIND_MINE;
            return e;
        }
    }

    public static final class Occurrence implements Comparable<Occurrence> {
        public final Event event; public final int jd;
        Occurrence(Event e, int jd) { this.event = e; this.jd = jd; }
        @Override public int compareTo(Occurrence o) { return Integer.compare(jd, o.jd); }
    }

    public static final List<Event> BUILT_IN = new ArrayList<>();
    public static final Event TET;
    public static final List<Event> CUNG = new ArrayList<>();

    private static void s(String n, int d, int m, boolean off, String note) { BUILT_IN.add(new Event(n, d, m, false, off, note)); }
    private static void l(String n, int d, int m, boolean off, String note) { BUILT_IN.add(new Event(n, d, m, true, off, note)); }

    static {
        s("Tết Dương lịch", 1, 1, true, "Nghỉ 1 ngày theo Bộ luật Lao động.");
        s("Ngày HS-SV Việt Nam", 9, 1, false, "");
        s("Thành lập Đảng CSVN", 3, 2, false, "Năm 1930.");
        s("Lễ Tình nhân", 14, 2, false, "");
        s("Ngày Thầy thuốc VN", 27, 2, false, "");
        s("Quốc tế Phụ nữ", 8, 3, false, "");
        s("Thành lập Đoàn TNCS", 26, 3, false, "Năm 1931.");
        s("Cá tháng Tư", 1, 4, false, "");
        s("Ngày Sách Việt Nam", 21, 4, false, "");
        s("Giải phóng miền Nam", 30, 4, true, "Năm 1975. Nghỉ 1 ngày.");
        s("Quốc tế Lao động", 1, 5, true, "Nghỉ 1 ngày.");
        s("Chiến thắng Điện Biên Phủ", 7, 5, false, "Năm 1954.");
        s("Sinh nhật Bác Hồ", 19, 5, false, "Năm 1890.");
        s("Quốc tế Thiếu nhi", 1, 6, false, "");
        s("Môi trường Thế giới", 5, 6, false, "");
        s("Báo chí Cách mạng VN", 21, 6, false, "");
        s("Gia đình Việt Nam", 28, 6, false, "");
        s("Thương binh Liệt sĩ", 27, 7, false, "");
        s("Cách mạng tháng Tám", 19, 8, false, "Năm 1945.");
        s("Quốc khánh", 2, 9, true, "Năm 1945. Nghỉ 2 ngày (2/9 và một ngày liền kề).");
        s("Giải phóng Thủ đô", 10, 10, false, "Năm 1954.");
        s("Doanh nhân Việt Nam", 13, 10, false, "");
        s("Phụ nữ Việt Nam", 20, 10, false, "");
        s("Halloween", 31, 10, false, "");
        s("Nhà giáo Việt Nam", 20, 11, false, "");
        s("Thành lập QĐND VN", 22, 12, false, "Năm 1944.");
        s("Đêm Giáng sinh", 24, 12, false, "");
        s("Lễ Giáng sinh", 25, 12, false, "");
        l("Tết Nguyên Đán", 1, 1, true, "Tết cả năm. Thường nghỉ 5 đến 9 ngày.");
        l("Mùng 2 Tết", 2, 1, true, "Tết nhà nội ngoại.");
        l("Mùng 3 Tết", 3, 1, true, "Tết thầy.");
        l("Vía Thần Tài", 10, 1, false, "Mua vàng lấy may, cúng Thần Tài.");
        l("Tết Nguyên Tiêu", 15, 1, false, "Rằm tháng Giêng, đi chùa cầu an.");
        l("Tết Hàn thực", 3, 3, false, "Làm bánh trôi, bánh chay.");
        l("Giỗ Tổ Hùng Vương", 10, 3, true, "Nghỉ 1 ngày.");
        l("Lễ Phật Đản", 15, 4, false, "");
        l("Tết Đoan Ngọ", 5, 5, false, "Diệt sâu bọ: ăn rượu nếp, trái cây.");
        l("Lễ Vu Lan", 15, 7, false, "Báo hiếu cha mẹ, xá tội vong nhân.");
        l("Tết Trung Thu", 15, 8, false, "Tết thiếu nhi, rước đèn, phá cỗ.");
        l("Tết Trùng Cửu", 9, 9, false, "");
        l("Tết Thường Tân", 10, 10, false, "Tết cơm mới.");
        l("Ông Công Ông Táo", 23, 12, false, "Tiễn Táo quân về trời, thả cá chép.");
        l("Tất niên", 29, 12, false, "Bữa cơm cuối năm.");
        l("Giao thừa", 30, 12, true, "Ngày cuối năm âm lịch.");
        TET = BUILT_IN.get(28);
        Event m1 = new Event("Mùng 1", 1, 0, true, false, "Cúng đầu tháng");
        m1.repeat = REPEAT_MONTH; m1.kind = KIND_CUNG;
        Event r = new Event("Rằm", 15, 0, true, false, "Cúng giữa tháng");
        r.repeat = REPEAT_MONTH; r.kind = KIND_CUNG;
        CUNG.add(m1); CUNG.add(r);
    }

    public static int daysInMonth(int m, int y) {
        int[] d = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        if (m == 2 && ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0)) return 29;
        return d[m - 1];
    }

    public static List<Event> all(List<Event> mine) {
        List<Event> l = new ArrayList<>(BUILT_IN);
        l.addAll(mine);
        return l;
    }

    public static List<Event> on(int jd, List<Event> list) {
        DayInfo i = DayInfo.of(jd);
        List<Event> out = new ArrayList<>();
        for (Event e : list) if (e.matches(i)) out.add(e);
        return out;
    }

    public static int next(Event e, int from, int horizon) {
        for (int j = from; j < from + horizon; j++) if (e.matches(DayInfo.of(j))) return j;
        return -1;
    }

    public static List<Occurrence> upcoming(int from, List<Event> list, int n) {
        List<Occurrence> out = new ArrayList<>();
        for (Event e : list) {
            int j = next(e, from, 420);
            if (j >= 0) out.add(new Occurrence(e, j));
        }
        Collections.sort(out);
        return out.size() > n ? new ArrayList<>(out.subList(0, n)) : out;
    }

    // ---------- Tết ----------
    /** JD của Tết sắp tới (hoặc hôm nay nếu hôm nay là mùng 1 Tết). */
    public static int nextTet(int today) {
        DayInfo i = DayInfo.of(today);
        if (i.lunar.month == 1 && i.lunar.day == 1 && !i.lunar.leap) return today;
        return LunarCalendar.tetJd(i.lunar.year + 1);
    }

    public static double lunarYearProgress(int today) {
        DayInfo i = DayInfo.of(today);
        int prev = LunarCalendar.tetJd(i.lunar.year), next = LunarCalendar.tetJd(i.lunar.year + 1);
        return (today - prev) / (double) (next - prev);
    }

    // ---------- Ngày tốt ----------
    public static final String[] PURPOSES = {"Cưới hỏi", "Khai trương", "Xuất hành", "Động thổ, xây nhà", "Mua xe, mua nhà"};
    private static final String[][] PURPOSE_TRUC = {
            {"Định", "Thành", "Khai"}, {"Mãn", "Định", "Thành", "Khai"}, {"Trừ", "Định", "Thành", "Khai"},
            {"Bình", "Định", "Thành"}, {"Mãn", "Thành", "Thu"}};
    private static final int[] TAM_NUONG = {3, 7, 13, 18, 22, 27}, NGUYET_KY = {5, 14, 23};

    public static List<DayInfo> goodDays(int from, int purpose, int birth, int n) {
        List<DayInfo> out = new ArrayList<>();
        String[] truc = PURPOSE_TRUC[purpose];
        for (int j = from + 1; j < from + 120 && out.size() < n; j++) {
            DayInfo i = DayInfo.of(j);
            if (!i.hoangDao || !in(truc, i.truc) || in(TAM_NUONG, i.lunar.day) || in(NGUYET_KY, i.lunar.day)) continue;
            if (i.rate(birth).r < 3) continue;
            out.add(i);
        }
        return out;
    }
    private static boolean in(String[] a, String v) { for (String x : a) if (x.equals(v)) return true; return false; }
    private static boolean in(int[] a, int v) { for (int x : a) if (x == v) return true; return false; }

    // ---------- Lưu sự kiện riêng ----------
    public static String toJson(List<Event> mine) {
        JSONArray a = new JSONArray();
        try { for (Event e : mine) a.put(e.toJson()); } catch (JSONException ignored) {}
        return a.toString();
    }

    public static List<Event> fromJson(String s) {
        List<Event> l = new ArrayList<>();
        if (s == null || s.isEmpty()) return l;
        try {
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) l.add(Event.fromJson(a.getJSONObject(i)));
        } catch (JSONException ignored) {}
        return l;
    }

    public static String inDays(int n) { return n == 0 ? "Hôm nay" : n == 1 ? "Ngày mai" : "Còn " + n + " ngày"; }
}
