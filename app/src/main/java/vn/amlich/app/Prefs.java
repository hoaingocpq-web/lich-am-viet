package vn.amlich.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Lưu cài đặt, sự kiện riêng và kiểu từng widget. */
final class Prefs {
    private Prefs() {}

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("amlich", Context.MODE_PRIVATE); }

    static int birth(Context c) { return sp(c).getInt("birth", 1982); }
    static void setBirth(Context c, int y) { sp(c).edit().putInt("birth", y).apply(); }

    static String name(Context c) { return sp(c).getString("name", ""); }
    static void setName(Context c, String s) { sp(c).edit().putString("name", s).apply(); }

    /** 0 = ngày lễ có sẵn trong app, 1 = Google Lịch "Ngày lễ ở Việt Nam". */
    static int holidaySource(Context c) { return sp(c).getInt("holSrc", 0); }
    static void setHolidaySource(Context c, int v) { sp(c).edit().putInt("holSrc", v).apply(); }

    /** Tên nơi xem thời tiết; rỗng = theo vị trí điện thoại. */
    static String weatherCity(Context c) { return sp(c).getString("wCity", ""); }
    static void setWeatherCity(Context c, String s) { sp(c).edit().putString("wCity", s).apply(); }

    static String slogan(Context c) { return sp(c).getString("slogan", ""); }
    static void setSlogan(Context c, String s) { sp(c).edit().putString("slogan", s).apply(); }

    static List<Holidays.Event> mine(Context c) {
        if (!sp(c).contains("mine")) {
            List<Holidays.Event> l = new java.util.ArrayList<>();
            Holidays.Event e = new Holidays.Event("Giỗ ông nội (ví dụ)", 12, 11, true, false, "");
            e.kind = Holidays.KIND_MINE;
            l.add(e);
            return l;
        }
        return Holidays.fromJson(sp(c).getString("mine", "[]"));
    }
    static void setMine(Context c, List<Holidays.Event> l) { sp(c).edit().putString("mine", Holidays.toJson(l)).apply(); }

    static boolean notify(Context c) { return sp(c).getBoolean("notify", true); }
    static void setNotify(Context c, boolean b) { sp(c).edit().putBoolean("notify", b).apply(); }
    static int notifyHour(Context c) { return sp(c).getInt("notifyHour", 7); }
    static void setNotifyHour(Context c, int h) { sp(c).edit().putInt("notifyHour", h).apply(); }

    static boolean lockScreen(Context c) { return sp(c).getBoolean("lock", false); }
    static void setLockScreen(Context c, boolean b) { sp(c).edit().putBoolean("lock", b).apply(); }

    /** Lịch tháng kiểu thẻ nền sáng (nổi bật) trong widget. */
    static boolean calCard(Context c) { return sp(c).getBoolean("calCard", true); }
    static void setCalCard(Context c, boolean b) { sp(c).edit().putBoolean("calCard", b).apply(); }

    static boolean lockWall(Context c) { return sp(c).getBoolean("lockWall", false); }
    static void setLockWall(Context c, boolean b) { sp(c).edit().putBoolean("lockWall", b).apply(); }

    static boolean showDevice(Context c) { return sp(c).getBoolean("showDevice", true); }
    static void setShowDevice(Context c, boolean b) { sp(c).edit().putBoolean("showDevice", b).apply(); }
    /** Các lịch điện thoại được hiện; rỗng = tất cả. */
    static Set<String> calIds(Context c) { return new HashSet<>(sp(c).getStringSet("calIds", new HashSet<String>())); }
    static void setCalIds(Context c, Set<String> s) { sp(c).edit().putStringSet("calIds", s).apply(); }

    // ---------- Kiểu widget ----------
    static final class Style {
        int alpha; boolean dark; int bg;
        Style(int alpha, boolean dark, int bg) { this.alpha = alpha; this.dark = dark; this.bg = bg; }
        int bgColor() { return (Math.round(alpha * 2.55f) << 24) | (bg & 0xFFFFFF); }
        boolean isGlass() { return (bg & 0xFFFFFF) == (GLASS & 0xFFFFFF); }
        boolean isClear() { return (bg & 0xFFFFFF) == (CLEAR & 0xFFFFFF); }
    }

    /** Mã màu đặc biệt cho nền kính 3D (ảnh nền riêng, không tô màu). */
    static final int GLASS = 0xFFFEFEFD;

    /** Mã màu đặc biệt cho nền trong như thư mục (ảnh nền riêng, chữ trắng). */
    static final int CLEAR = 0xFFFEFEFC;

    /** Nền mặc định của thẻ đồng hồ: trong như thư mục, chữ trắng. */
    static Style frost() { return new Style(100, false, CLEAR); }
    static Style clear() { return new Style(100, false, CLEAR); }

    /** Thẻ 4x2: 0 = bên phải là lịch tháng, 1 = thời tiết. */
    static int clockMode(Context c, int id) { return sp(c).getInt("cm_" + id, 0); }
    static void setClockMode(Context c, int id, int m) { sp(c).edit().putInt("cm_" + id, m).apply(); }

    static Style defStyle(Context c) {
        SharedPreferences p = sp(c);
        if (!p.contains("defBg")) return clear();
        return new Style(p.getInt("defAlpha", 100), p.getBoolean("defDark", false), p.getInt("defBg", CLEAR));
    }
    static void setDefStyle(Context c, Style s) {
        sp(c).edit().putInt("defAlpha", s.alpha).putBoolean("defDark", s.dark).putInt("defBg", s.bg).apply();
    }

    static Style widgetStyle(Context c, int id) {
        return widgetStyle(c, id, -1);
    }

    /** Thẻ đồng hồ mặc định nền trắng đặc, chữ tối (giống đồng hồ của máy). */
    static Style widgetStyle(Context c, int id, int kind) {
        SharedPreferences p = sp(c);
        if (!p.contains("wa_" + id)) return kind == Widgets.CLOCK ? frost() : defStyle(c);
        return new Style(p.getInt("wa_" + id, 0), p.getBoolean("wd_" + id, false), p.getInt("wb_" + id, 0xFF000000));
    }
    static void setWidgetStyle(Context c, int id, Style s) {
        sp(c).edit().putInt("wa_" + id, s.alpha).putBoolean("wd_" + id, s.dark).putInt("wb_" + id, s.bg).apply();
    }
    static void removeWidget(Context c, int id) {
        sp(c).edit().remove("wa_" + id).remove("wd_" + id).remove("wb_" + id).remove("cd_" + id).apply();
    }

    // ---------- Đếm ngược (id = -1: trong app) ----------
    static Countdown countdown(Context c, int id) {
        Countdown cd = Countdown.fromJson(sp(c).getString(id < 0 ? "cd_app" : "cd_" + id, null));
        if (cd == null && id >= 0) cd = Countdown.fromJson(sp(c).getString("cd_app", null));
        return cd == null ? Countdown.tet() : cd;
    }
    static void setCountdown(Context c, int id, Countdown cd) {
        sp(c).edit().putString(id < 0 ? "cd_app" : "cd_" + id, cd.toJson()).apply();
    }

    /** Bản 1.0.1 để widget trong suốt hoàn toàn nên khó đọc trên ảnh nền: thêm nền mờ 30%. */
    static void migrate(Context c) {
        SharedPreferences p = sp(c);
        if (p.getInt("ver", 0) >= 2) return;
        SharedPreferences.Editor e = p.edit();
        for (String k : p.getAll().keySet()) {
            if (k.startsWith("wa_") && p.getInt(k, 0) == 0) e.putInt(k, 30);
        }
        if (p.getInt("defAlpha", 30) == 0) e.putInt("defAlpha", 30);
        e.putInt("ver", 2).apply();
    }

    /** Bản 1.0.4: thẻ đồng hồ, thời tiết dùng nền sáng mờ để không bị chìm vào ảnh nền. */
    static void migrate3(Context c, int[] clockIds) {
        SharedPreferences p = sp(c);
        if (p.getInt("ver", 0) >= 5) return;
        for (int id : clockIds) setWidgetStyle(c, id, clear()); // 1.0.7: nền trong như thư mục
        p.edit().putInt("ver", 5).apply();
    }

    static boolean autoMove(Context c) { return sp(c).getBoolean("autoMove", false); }
    static void setAutoMove(Context c, boolean b) { sp(c).edit().putBoolean("autoMove", b).apply(); }
}
