package vn.amlich.app;

/** Thuật toán âm lịch Việt Nam (Hồ Ngọc Đức), múi giờ +7. */
public final class LunarCalendar {
    public static final double TZ = 7.0;
    private static final double SYN = 29.530588853;

    private LunarCalendar() {}

    /** Kết quả đổi ngày. */
    public static final class Lunar {
        public final int day, month, year;
        public final boolean leap;
        public final int monthStartJd;
        Lunar(int d, int m, int y, boolean leap, int ms) {
            this.day = d; this.month = m; this.year = y; this.leap = leap; this.monthStartJd = ms;
        }
    }

    public static int jdFromDate(int dd, int mm, int yy) {
        int a = (14 - mm) / 12, y = yy + 4800 - a, m = mm + 12 * a - 3;
        int jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045;
        if (jd < 2299161) jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083;
        return jd;
    }

    /** Trả về {ngày, tháng, năm}. */
    public static int[] jdToDate(int jd) {
        int a, b, c;
        if (jd > 2299160) { a = jd + 32044; b = (4 * a + 3) / 146097; c = a - (b * 146097) / 4; }
        else { b = 0; c = jd + 32082; }
        int d = (4 * c + 3) / 1461, e = c - (1461 * d) / 4, m = (5 * e + 2) / 153;
        return new int[]{e - (153 * m + 2) / 5 + 1, m + 3 - 12 * (m / 10), b * 100 + d - 4800 + m / 10};
    }

    /** Thời điểm sóc thứ k (JD, giờ UT). */
    public static double newMoon(int k) {
        double T = k / 1236.85, T2 = T * T, T3 = T2 * T, dr = Math.PI / 180;
        double jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3;
        jd1 += 0.00033 * Math.sin((166.56 + 132.87 * T - 0.009173 * T2) * dr);
        double M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3;
        double Mpr = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3;
        double F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3;
        double c1 = (0.1734 - 0.000393 * T) * Math.sin(M * dr) + 0.0021 * Math.sin(2 * dr * M);
        c1 = c1 - 0.4068 * Math.sin(Mpr * dr) + 0.0161 * Math.sin(dr * 2 * Mpr);
        c1 = c1 - 0.0004 * Math.sin(dr * 3 * Mpr);
        c1 = c1 + 0.0104 * Math.sin(dr * 2 * F) - 0.0051 * Math.sin(dr * (M + Mpr));
        c1 = c1 - 0.0074 * Math.sin(dr * (M - Mpr)) + 0.0004 * Math.sin(dr * (2 * F + M));
        c1 = c1 - 0.0004 * Math.sin(dr * (2 * F - M)) - 0.0006 * Math.sin(dr * (2 * F + Mpr));
        c1 = c1 + 0.0010 * Math.sin(dr * (2 * F - Mpr)) + 0.0005 * Math.sin(dr * (2 * Mpr + M));
        double deltat = T < -11
                ? 0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3
                : -0.000278 + 0.000265 * T + 0.000262 * T2;
        return jd1 + c1 - deltat;
    }

    static int newMoonDay(int k) { return (int) Math.floor(newMoon(k) + 0.5 + TZ / 24); }

    /** Kinh độ Mặt Trời (độ, 0..360) tại thời điểm jdn (UT). */
    public static double sunLongitude(double jdn) {
        double T = (jdn - 2451545.0) / 36525, T2 = T * T, dr = Math.PI / 180;
        double M = 357.52910 + 35999.05030 * T - 0.0001559 * T2 - 0.00000048 * T * T2;
        double L0 = 280.46645 + 36000.76983 * T + 0.0003032 * T2;
        double DL = (1.914600 - 0.004817 * T - 0.000014 * T2) * Math.sin(dr * M);
        DL += (0.019993 - 0.000101 * T) * Math.sin(dr * 2 * M) + 0.000290 * Math.sin(dr * 3 * M);
        double L = (L0 + DL) % 360;
        return L < 0 ? L + 360 : L;
    }

    private static int sunSeg(int dayNumber) {
        return (int) Math.floor(sunLongitude(dayNumber - 0.5 - TZ / 24) / 30);
    }

    private static int lunarMonth11(int yy) {
        int off = jdFromDate(31, 12, yy) - 2415021;
        int k = (int) Math.floor(off / SYN);
        int nm = newMoonDay(k);
        if (sunSeg(nm) >= 9) nm = newMoonDay(k - 1);
        return nm;
    }

    private static int leapMonthOffset(int a11) {
        int k = (int) Math.floor((a11 - 2415021.076998695) / SYN + 0.5);
        int last, i = 1, arc = sunSeg(newMoonDay(k + i));
        do { last = arc; i++; arc = sunSeg(newMoonDay(k + i)); } while (arc != last && i < 14);
        return i - 1;
    }

    public static Lunar solarToLunar(int dd, int mm, int yy) {
        int dn = jdFromDate(dd, mm, yy);
        int k = (int) Math.floor((dn - 2415021.076998695) / SYN);
        int ms = newMoonDay(k + 1);
        if (ms > dn) ms = newMoonDay(k);
        int a11 = lunarMonth11(yy), b11 = a11, ly;
        if (a11 >= ms) { ly = yy; a11 = lunarMonth11(yy - 1); }
        else { ly = yy + 1; b11 = lunarMonth11(yy + 1); }
        int ld = dn - ms + 1, diff = (int) Math.floor((ms - a11) / 29.0);
        boolean leap = false;
        int lm = diff + 11;
        if (b11 - a11 > 365) {
            int lmd = leapMonthOffset(a11);
            if (diff >= lmd) { lm = diff + 10; if (diff == lmd) leap = true; }
        }
        if (lm > 12) lm -= 12;
        if (lm >= 11 && diff < 4) ly -= 1;
        return new Lunar(ld, lm, ly, leap, ms);
    }

    public static Lunar fromJd(int jd) {
        int[] d = jdToDate(jd);
        return solarToLunar(d[0], d[1], d[2]);
    }

    /** Đổi âm sang dương, trả về JD hoặc -1 nếu không có tháng nhuận đó. */
    public static int lunarToJd(int ld, int lm, int ly, boolean leap) {
        int a11, b11;
        if (lm < 11) { a11 = lunarMonth11(ly - 1); b11 = lunarMonth11(ly); }
        else { a11 = lunarMonth11(ly); b11 = lunarMonth11(ly + 1); }
        int k = (int) Math.floor(0.5 + (a11 - 2415021.076998695) / SYN);
        int off = lm - 11;
        if (off < 0) off += 12;
        if (b11 - a11 > 365) {
            int lo = leapMonthOffset(a11);
            int leapMonth = lo - 2;
            if (leapMonth < 0) leapMonth += 12;
            if (leap && lm != leapMonth) return -1;
            else if (leap || off >= lo) off += 1;
        } else if (leap) {
            return -1;
        }
        return newMoonDay(k + off) + ld - 1;
    }

    /** Số ngày của tháng âm bắt đầu tại monthStartJd (29 hoặc 30). */
    public static int monthLength(int monthStartJd) {
        return fromJd(monthStartJd + 29).day == 1 ? 29 : 30;
    }

    /** JD của mùng 1 Tết năm âm ly. */
    public static int tetJd(int ly) { return lunarToJd(1, 1, ly, false); }

    /** Tuổi trăng (ngày) lúc 19 giờ giờ Việt Nam của ngày jd. */
    public static double moonAge(int jd) {
        double t = jd - 0.5 + (19 - TZ) / 24;
        int k = (int) Math.floor((t - 2415021.076998695) / SYN);
        while (newMoon(k + 1) <= t) k++;
        while (newMoon(k) > t) k--;
        return t - newMoon(k);
    }

    public static double synodic() { return SYN; }
}
