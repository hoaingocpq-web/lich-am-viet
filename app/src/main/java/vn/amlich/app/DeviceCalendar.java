package vn.amlich.app;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

/** Đọc, ghi lịch trên điện thoại: Google Lịch, Outlook (Exchange, Microsoft 365) và các lịch đã đồng bộ. */
final class DeviceCalendar {
    static final String TAG = "[Lịch Âm Việt]";

    static final class Cal {
        long id; String name, account, type, owner; int color; boolean writable;
        String source() { return isHoliday() ? "Google · Ngày lễ" : sourceOf(type, name); }
        boolean isHoliday() {
            String o = owner == null ? "" : owner.toLowerCase(), n = name == null ? "" : name.toLowerCase();
            return o.contains("#holiday@group.v.calendar.google.com") || n.contains("ngày lễ") || n.contains("holiday");
        }
    }

    static final class Ev {
        String title, source, location, joinUrl; int jd, color; long begin, end; boolean allDay, teams;
        String timeText() {
            if (allDay) return "Cả ngày";
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US);
            return f.format(new java.util.Date(begin));
        }
        String endText() {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US);
            return allDay ? "" : f.format(new java.util.Date(end));
        }
    }

    static final java.util.regex.Pattern JOIN = java.util.regex.Pattern.compile(
            "https://(teams\\.microsoft\\.com|teams\\.live\\.com)/[^\\s<>\"']+");

    static boolean canRead(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    static boolean canWrite(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    static String sourceOf(String accountType, String name) {
        String t = accountType == null ? "" : accountType.toLowerCase();
        if (t.contains("google")) return "Google";
        if (t.contains("exchange") || t.contains("outlook") || t.contains("microsoft") || t.contains("office") || t.contains("eas")) return "Outlook";
        if (t.contains("samsung")) return "Samsung";
        if (t.equals("local") || t.contains("local")) return "Máy";
        return name == null ? "Khác" : name;
    }

    static List<Cal> calendars(Context c) {
        List<Cal> out = new ArrayList<>();
        if (!canRead(c)) return out;
        String[] proj = {CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.CALENDAR_COLOR, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                CalendarContract.Calendars.OWNER_ACCOUNT};
        try (Cursor cur = c.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, proj, null, null, null)) {
            while (cur != null && cur.moveToNext()) {
                Cal k = new Cal();
                k.id = cur.getLong(0); k.name = cur.getString(1); k.account = cur.getString(2); k.type = cur.getString(3);
                k.color = cur.getInt(4);
                k.writable = cur.getInt(5) >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR;
                k.owner = cur.getString(6);
                out.add(k);
            }
        } catch (Exception ignored) {}
        return out;
    }

    static long jdToMillisLocal(int jd) {
        int[] d = LunarCalendar.jdToDate(jd);
        Calendar cal = Calendar.getInstance();
        cal.clear(); cal.set(d[2], d[1] - 1, d[0], 0, 0, 0);
        return cal.getTimeInMillis();
    }

    static long jdToMillisUtc(int jd) {
        int[] d = LunarCalendar.jdToDate(jd);
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.clear(); cal.set(d[2], d[1] - 1, d[0], 0, 0, 0);
        return cal.getTimeInMillis();
    }

    private static int millisToJd(long ms, TimeZone tz) {
        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(ms);
        return LunarCalendar.jdFromDate(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR));
    }

    /** Sự kiện, cuộc họp (không gồm lịch ngày lễ) trong khoảng [fromJd, toJd]. calIds rỗng = tất cả lịch. */
    static List<Ev> events(Context c, int fromJd, int toJd, Set<String> calIds) {
        return query(c, fromJd, toJd, calIds, false);
    }

    /** Sự kiện của các lịch ngày lễ (vd. Google "Ngày lễ ở Việt Nam"). */
    static List<Ev> holidayEvents(Context c, int fromJd, int toJd) {
        return query(c, fromJd, toJd, null, true);
    }

    static boolean hasHolidayCalendar(Context c) {
        for (Cal k : calendars(c)) if (k.isHoliday()) return true;
        return false;
    }

    private static List<Ev> query(Context c, int fromJd, int toJd, Set<String> calIds, boolean holidays) {
        List<Ev> out = new ArrayList<>();
        if (!canRead(c)) return out;
        List<Cal> cals = calendars(c);
        java.util.Map<Long, Cal> byId = new java.util.HashMap<>();
        for (Cal k : cals) byId.put(k.id, k);
        Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(b, jdToMillisLocal(fromJd) - 86400000L);
        ContentUris.appendId(b, jdToMillisLocal(toJd + 1) + 86400000L);
        String[] proj = {CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.CALENDAR_ID, CalendarContract.Instances.DISPLAY_COLOR,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME, CalendarContract.Instances.DESCRIPTION,
                CalendarContract.Instances.END, CalendarContract.Instances.EVENT_LOCATION};
        try (Cursor cur = c.getContentResolver().query(b.build(), proj, null, null, CalendarContract.Instances.BEGIN + " ASC")) {
            while (cur != null && cur.moveToNext()) {
                long cid = cur.getLong(3);
                Cal k = byId.get(cid);
                boolean hol = k != null && k.isHoliday();
                if (hol != holidays) continue;
                if (!holidays && calIds != null && !calIds.isEmpty() && !calIds.contains(String.valueOf(cid))) continue;
                String desc = cur.getString(6);
                if (desc != null && desc.contains(TAG)) continue; // sự kiện do app tự thêm
                Ev e = new Ev();
                e.title = cur.getString(0);
                if (e.title == null || e.title.isEmpty()) e.title = "(Không tên)";
                e.allDay = cur.getInt(2) == 1;
                e.begin = cur.getLong(1);
                e.end = cur.getLong(7);
                e.jd = millisToJd(e.begin, e.allDay ? TimeZone.getTimeZone("UTC") : TimeZone.getDefault());
                if (e.jd < fromJd || e.jd > toJd) continue;
                e.color = cur.getInt(4);
                e.location = cur.getString(8);
                String hay = (desc == null ? "" : desc) + " " + (e.location == null ? "" : e.location);
                java.util.regex.Matcher m = JOIN.matcher(hay);
                if (m.find()) e.joinUrl = m.group();
                e.teams = e.joinUrl != null || hay.toLowerCase().contains("microsoft teams");
                e.source = k == null ? sourceOf(null, cur.getString(5)) : k.source();
                out.add(e);
            }
        } catch (Exception ignored) {}
        return out;
    }

    /** Ghi lịch âm vào một lịch (Google/Outlook). Xóa bản cũ do app thêm trước đó để không bị trùng. */
    static int writeLunar(Context c, long calId, boolean le, boolean cung, boolean mine, int years, List<Holidays.Event> mineList) {
        if (!canWrite(c)) return -1;
        deleteAppEvents(c, calId);
        int today = DayInfo.todayJd();
        DayInfo ti = DayInfo.of(today);
        List<Object[]> items = new ArrayList<>();
        for (int y = ti.lunar.year; y < ti.lunar.year + years; y++) {
            if (le) for (Holidays.Event h : Holidays.BUILT_IN) {
                if (!h.lunar) continue;
                int jd = h.day == 30 ? LunarCalendar.tetJd(y + 1) - 1 : LunarCalendar.lunarToJd(h.day, h.month, y, false);
                if (jd >= today) items.add(new Object[]{h.name, jd, "Âm lịch " + h.day + "/" + h.month + (h.note.isEmpty() ? "" : ". " + h.note)});
            }
            if (mine) for (Holidays.Event e : mineList) {
                if (!e.lunar || e.repeat != Holidays.REPEAT_YEAR) continue;
                int jd = LunarCalendar.lunarToJd(e.day, e.month, y, false);
                if (DayInfo.of(jd).lunar.day != e.day) jd = LunarCalendar.lunarToJd(29, e.month, y, false);
                if (jd >= today) items.add(new Object[]{e.name, jd, "Âm lịch " + e.day + "/" + e.month});
            }
        }
        if (cung) {
            int start = ti.lunar.monthStartJd;
            for (int k = 0; k < 12; k++) {
                int len = LunarCalendar.monthLength(start);
                LunarCalendar.Lunar L = LunarCalendar.fromJd(start);
                if (start >= today) items.add(new Object[]{"Mùng 1 tháng " + L.month, start, "Ngày tế lễ đầu tháng"});
                if (start + 14 >= today) items.add(new Object[]{"Rằm tháng " + L.month, start + 14, "Ngày tế lễ giữa tháng"});
                start += len;
            }
        }
        ContentResolver cr = c.getContentResolver();
        int n = 0;
        for (Object[] it : items) {
            int jd = (Integer) it[1];
            ContentValues v = new ContentValues();
            v.put(CalendarContract.Events.CALENDAR_ID, calId);
            v.put(CalendarContract.Events.TITLE, (String) it[0]);
            v.put(CalendarContract.Events.DESCRIPTION, it[2] + "\n" + TAG);
            v.put(CalendarContract.Events.DTSTART, jdToMillisUtc(jd));
            v.put(CalendarContract.Events.DTEND, jdToMillisUtc(jd + 1));
            v.put(CalendarContract.Events.ALL_DAY, 1);
            v.put(CalendarContract.Events.EVENT_TIMEZONE, "UTC");
            v.put(CalendarContract.Events.HAS_ALARM, 1);
            try {
                Uri u = cr.insert(CalendarContract.Events.CONTENT_URI, v);
                if (u == null) continue;
                ContentValues r = new ContentValues();
                r.put(CalendarContract.Reminders.EVENT_ID, ContentUris.parseId(u));
                r.put(CalendarContract.Reminders.MINUTES, 17 * 60); // 7 giờ sáng hôm trước
                r.put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT);
                cr.insert(CalendarContract.Reminders.CONTENT_URI, r);
                n++;
            } catch (Exception ignored) {}
        }
        return n;
    }

    static int deleteAppEvents(Context c, long calId) {
        if (!canWrite(c)) return -1;
        try {
            return c.getContentResolver().delete(CalendarContract.Events.CONTENT_URI,
                    CalendarContract.Events.CALENDAR_ID + "=? AND " + CalendarContract.Events.DESCRIPTION + " LIKE ?",
                    new String[]{String.valueOf(calId), "%" + TAG + "%"});
        } catch (Exception e) { return 0; }
    }
}
