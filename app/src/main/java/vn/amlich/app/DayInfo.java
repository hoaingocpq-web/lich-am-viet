package vn.amlich.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Thông tin một ngày: âm lịch, can chi, hoàng đạo, trực, tiết khí, giờ tốt, pha trăng. */
public final class DayInfo {
    public static final String[] CAN = {"Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"};
    public static final String[] CHI = {"Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"};
    public static final String[] CON_GIAP = {"chuột", "trâu", "hổ", "mèo", "rồng", "rắn", "ngựa", "dê", "khỉ", "gà", "chó", "heo"};
    static final String[] GIO = {"23-1", "1-3", "3-5", "5-7", "7-9", "9-11", "11-13", "13-15", "15-17", "17-19", "19-21", "21-23"};
    static final String[] THAN = {"Thanh Long", "Minh Đường", "Thiên Hình", "Chu Tước", "Kim Quỹ", "Bảo Quang",
            "Bạch Hổ", "Ngọc Đường", "Thiên Lao", "Nguyên Vũ", "Tư Mệnh", "Câu Trận"};
    static final int[] HD = {0, 1, 4, 5, 7, 10};
    public static final String[] TRUC = {"Kiến", "Trừ", "Mãn", "Bình", "Định", "Chấp", "Phá", "Nguy", "Thành", "Thu", "Khai", "Bế"};
    static final int[] TRUC_TOT = {1, 4, 5, 8, 10};
    static final String[] TIET = {"Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng", "Hạ chí",
            "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ", "Thu phân", "Hàn lộ", "Sương giáng", "Lập đông",
            "Tiểu tuyết", "Đại tuyết", "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập"};
    public static final String[] WEEKDAY = {"Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
    static final String[] NAPAM = {"Hải Trung Kim", "Lư Trung Hỏa", "Đại Lâm Mộc", "Lộ Bàng Thổ", "Kiếm Phong Kim",
            "Sơn Đầu Hỏa", "Giản Hạ Thủy", "Thành Đầu Thổ", "Bạch Lạp Kim", "Dương Liễu Mộc", "Tuyền Trung Thủy",
            "Ốc Thượng Thổ", "Tích Lịch Hỏa", "Tùng Bách Mộc", "Trường Lưu Thủy", "Sa Trung Kim", "Sơn Hạ Hỏa",
            "Bình Địa Mộc", "Bích Thượng Thổ", "Kim Bạch Kim", "Phú Đăng Hỏa", "Thiên Hà Thủy", "Đại Trạch Thổ",
            "Thoa Xuyến Kim", "Tang Đố Mộc", "Đại Khê Thủy", "Sa Trung Thổ", "Thiên Thượng Hỏa", "Thạch Lựu Mộc", "Đại Hải Thủy"};

    public final int jd, day, month, year, weekday; // weekday 0 = CN
    public final LunarCalendar.Lunar lunar;
    public final int monthLen;
    public final int dayChi, dayCan;
    public final String canChiDay, canChiMonth, canChiYear;
    public final String than, truc, tiet;
    public final boolean hoangDao, trucTot;
    public final int[] gioTot;

    private DayInfo(int jd) {
        this.jd = jd;
        int[] d = LunarCalendar.jdToDate(jd);
        day = d[0]; month = d[1]; year = d[2];
        weekday = (jd + 1) % 7;
        lunar = LunarCalendar.solarToLunar(day, month, year);
        monthLen = LunarCalendar.monthLength(lunar.monthStartJd);
        dayCan = (jd + 9) % 10;
        dayChi = (jd + 1) % 12;
        canChiDay = CAN[dayCan] + " " + CHI[dayChi];
        int mCan = (lunar.year * 12 + lunar.month + 3) % 10, mChi = (lunar.month + 1) % 12;
        canChiMonth = CAN[mCan] + " " + CHI[mChi] + (lunar.leap ? " (nhuận)" : "");
        canChiYear = yearName(lunar.year);
        int thanIdx = (dayChi - ((lunar.month - 1) % 6) * 2 + 12) % 12;
        than = THAN[thanIdx];
        hoangDao = contains(HD, thanIdx);
        double sl = LunarCalendar.sunLongitude(jd + 0.5 - LunarCalendar.TZ / 24);
        int tietMonthChi = (2 + (int) Math.floor(((sl - 315 + 360) % 360) / 30)) % 12;
        int trucIdx = (dayChi - tietMonthChi + 12) % 12;
        truc = TRUC[trucIdx];
        trucTot = contains(TRUC_TOT, trucIdx);
        tiet = TIET[(int) Math.floor(sl / 15) % 24];
        int hStart = (8 + (dayChi % 6) * 2) % 12;
        gioTot = new int[6];
        for (int i = 0; i < 6; i++) gioTot[i] = (hStart + HD[i]) % 12;
        Arrays.sort(gioTot);
    }

    private static final java.util.Map<Integer, DayInfo> CACHE = new java.util.LinkedHashMap<Integer, DayInfo>(512, 0.75f, true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Integer, DayInfo> e) { return size() > 900; }
    };

    public static synchronized DayInfo of(int jd) {
        DayInfo i = CACHE.get(jd);
        if (i == null) { i = new DayInfo(jd); CACHE.put(jd, i); }
        return i;
    }

    public static int todayJd() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return LunarCalendar.jdFromDate(c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.YEAR));
    }

    public static String yearName(int y) { return CAN[(y + 6) % 10] + " " + CHI[(y + 8) % 12]; }

    private static boolean contains(int[] a, int v) { for (int x : a) if (x == v) return true; return false; }

    public String xung() { return CHI[(dayChi + 6) % 12]; }

    public String gioTotText(int max, boolean withHours) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(max, gioTot.length); i++) {
            if (i > 0) sb.append(", ");
            sb.append(CHI[gioTot[i]]);
            if (withHours) sb.append(" (").append(GIO[gioTot[i]]).append("h)");
        }
        return sb.toString();
    }

    public List<String> gioTotChips() {
        List<String> l = new ArrayList<>();
        for (int g : gioTot) l.add(CHI[g] + " (" + GIO[g] + "h)");
        return l;
    }

    public int isoWeek() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setFirstDayOfWeek(java.util.Calendar.MONDAY);
        c.setMinimalDaysInFirstWeek(4);
        c.set(year, month - 1, day);
        return c.get(java.util.Calendar.WEEK_OF_YEAR);
    }

    public String lunarText() {
        return pad(lunar.day) + "/" + pad(lunar.month) + (lunar.leap ? " nhuận" : "");
    }

    public String dateText() { return pad(day) + "/" + pad(month) + "/" + year; }

    public static String dateText(int jd) { return of(jd).dateText(); }

    public static String pad(int n) { return n < 10 ? "0" + n : String.valueOf(n); }

    // ---------- Tuổi ----------
    public static final class Age {
        public final int can, chi; public final String name, napam;
        Age(int birth) {
            can = (birth + 6) % 10; chi = (birth + 8) % 12;
            name = CAN[can] + " " + CHI[chi];
            napam = NAPAM[(((birth - 4) % 60) + 60) % 60 / 2];
        }
    }
    public static Age age(int birth) { return new Age(birth); }

    public static final class Rating {
        public final int r; public final String label, why;
        Rating(int r, String why) {
            this.r = r; this.why = why;
            this.label = new String[]{"Xấu", "Kém", "Trung bình", "Khá", "Tốt"}[r];
        }
    }

    public Rating rate(int birth) {
        int a = age(birth).chi, b = dayChi, d = (b - a + 12) % 12;
        if (d == 6) return new Rating(0, "Ngày xung với tuổi");
        if ((a + b) % 12 == 7) return new Rating(1, "Ngày hại với tuổi");
        if ((a + b) % 12 == 1) return new Rating(hoangDao ? 4 : 3, "Lục hợp với tuổi");
        if (d == 4 || d == 8) return new Rating(hoangDao ? 4 : 3, "Tam hợp với tuổi");
        return new Rating(hoangDao ? 3 : 2, "Không xung khắc");
    }

    // ---------- Pha trăng ----------
    public static final class Moon {
        public final double age, fraction, angle, illum;
        public final String name, see, rise, set;
        Moon(int jd) {
            age = LunarCalendar.moonAge(jd);
            fraction = age / LunarCalendar.synodic();
            angle = fraction * 2 * Math.PI;
            illum = (1 - Math.cos(angle)) / 2;
            double[] lim = {0.034, 0.216, 0.284, 0.466, 0.534, 0.716, 0.784, 0.966, 1.01};
            String[] names = {"Trăng mới (sóc)", "Lưỡi liềm đầu tháng", "Bán nguyệt đầu tháng (thượng huyền)", "Trăng trương đầu tháng",
                    "Trăng tròn (vọng)", "Trăng khuyết cuối tháng", "Bán nguyệt cuối tháng (hạ huyền)", "Lưỡi liềm cuối tháng", "Trăng mới (sóc)"};
            String[] sees = {"Không thấy trăng", "Thấy lúc chiều tối, phía tây", "Đẹp nhất lúc chập tối", "Thấy từ chiều đến nửa đêm",
                    "Thấy suốt đêm", "Thấy từ tối muộn đến sáng", "Thấy sau nửa đêm", "Thấy lúc rạng sáng, phía đông", "Không thấy trăng"};
            int i = 0;
            while (fraction >= lim[i]) i++;
            name = names[i]; see = sees[i];
            double riseMin = (6 * 60 + age * 48.8) % 1440, setMin = (riseMin + 745) % 1440;
            rise = hm(riseMin); set = hm(setMin);
        }
        private static String hm(double m) {
            int t = (int) Math.round(m) % 1440;
            return pad(t / 60) + ":" + pad(t % 60);
        }
        public String shortName() { int p = name.indexOf(" ("); return p > 0 ? name.substring(0, p) : name; }
    }

    public Moon moon() { return new Moon(jd); }
}
