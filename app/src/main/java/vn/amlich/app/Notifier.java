package vn.amlich.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.List;

/** Thông báo mùng 1, rằm, ngày lễ, sự kiện. */
final class Notifier {
    static final String CH = "nhac";

    static void post(Context c, boolean test) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CH, "Nhắc lễ tết, mùng 1, rằm", NotificationManager.IMPORTANCE_DEFAULT));
        int t = DayInfo.todayJd();
        List<Holidays.Event> all = new ArrayList<>(Holidays.all(Prefs.mine(c)));
        all.addAll(Holidays.CUNG);
        List<String> lines = new ArrayList<>();
        for (Holidays.Event e : Holidays.on(t, all)) lines.add("Hôm nay: " + label(e, DayInfo.of(t)));
        for (Holidays.Event e : Holidays.on(t + 1, all)) lines.add("Ngày mai: " + label(e, DayInfo.of(t + 1)));
        int tet = Holidays.nextTet(t);
        if (tet - t == 30 || tet - t == 7) lines.add("Còn " + (tet - t) + " ngày nữa là Tết " + DayInfo.of(tet).canChiYear);
        if (lines.isEmpty()) {
            if (!test) return;
            DayInfo i = DayInfo.of(t);
            lines.add("Hôm nay âm lịch " + i.lunarText() + ", ngày " + i.canChiDay + ". Tết còn " + (tet - t) + " ngày.");
        }
        Intent open = new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_HOLI);
        PendingIntent pi = PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        StringBuilder sb = new StringBuilder();
        for (String s : lines) { if (sb.length() > 0) sb.append('\n'); sb.append(s); }
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(lines.get(0))
                .setContentText(lines.size() > 1 ? lines.get(1) : "Lịch Âm Việt")
                .setStyle(new Notification.BigTextStyle().bigText(sb.toString()))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        try { nm.notify(1, n); } catch (SecurityException ignored) {}
    }

    static final String CH_LOCK = "manhinhkhoa";

    /** Thông báo cố định hiện ngày âm và đếm ngược trên màn hình khóa. */
    static void lockScreen(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (!Prefs.lockScreen(c)) { nm.cancel(2); return; }
        NotificationChannel ch = new NotificationChannel(CH_LOCK, "Lịch trên màn hình khóa", NotificationManager.IMPORTANCE_LOW);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
        int t = DayInfo.todayJd();
        DayInfo i = DayInfo.of(t);
        Countdown cd = Prefs.countdown(c, -1);
        int target = cd.targetJd(t);
        String count = target > t ? cd.title(t) + " còn " + (target - t) + " ngày" : target == t ? "Hôm nay: " + cd.title(t) : cd.title(t);
        Intent open = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 8, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CH_LOCK)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(DayInfo.WEEKDAY[i.weekday] + " " + i.day + "/" + i.month + " · Âm " + i.lunar.day + "/" + i.lunar.month + " " + i.canChiYear)
                .setContentText(count + " · Giờ tốt: " + i.gioTotText(3, false))
                .setStyle(new Notification.BigTextStyle().bigText(count + "\nNgày " + i.canChiDay + " · " + (i.hoangDao ? "Hoàng đạo" : "Hắc đạo")
                        + " · Giờ tốt: " + i.gioTotText(3, false) + "\n“ " + Slogans.forDay(t, Prefs.slogan(c))))
                .setOngoing(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(pi)
                .build();
        try { nm.notify(2, n); } catch (SecurityException ignored) {}
    }

    private static String label(Holidays.Event e, DayInfo i) {
        if (e.kind == Holidays.KIND_CUNG) return e.name + " tháng " + i.lunar.month + " âm lịch";
        return e.name + (e.lunar ? " (âm " + i.lunar.day + "/" + i.lunar.month + ")" : "");
    }
}
