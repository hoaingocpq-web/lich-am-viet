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

    static String slogan(Context c) { return sp(c).getString("slogan", ""); }
    static void setSlogan(Context c, String s) { sp(c).edit().putString("slogan", s).apply(); }

    static List<Holidays.Event> mine(Context c) {
        if (!sp(c).contains("mine")) {
            List<Holidays.Event> l = new java.util.ArrayList<>();
            Holidays.Event e = new Holidays.Event("Giỗ ông nội (ví dụ, có thể xóa)", 12, 11, true, false, "");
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
    }

    static Style defStyle(Context c) {
        SharedPreferences p = sp(c);
        return new Style(p.getInt("defAlpha", 0), p.getBoolean("defDark", false), p.getInt("defBg", 0xFF000000));
    }
    static void setDefStyle(Context c, Style s) {
        sp(c).edit().putInt("defAlpha", s.alpha).putBoolean("defDark", s.dark).putInt("defBg", s.bg).apply();
    }

    static Style widgetStyle(Context c, int id) {
        SharedPreferences p = sp(c);
        if (!p.contains("wa_" + id)) return defStyle(c);
        return new Style(p.getInt("wa_" + id, 0), p.getBoolean("wd_" + id, false), p.getInt("wb_" + id, 0xFF000000));
    }
    static void setWidgetStyle(Context c, int id, Style s) {
        sp(c).edit().putInt("wa_" + id, s.alpha).putBoolean("wd_" + id, s.dark).putInt("wb_" + id, s.bg).apply();
    }
    static void removeWidget(Context c, int id) {
        sp(c).edit().remove("wa_" + id).remove("wd_" + id).remove("wb_" + id).apply();
    }
}
