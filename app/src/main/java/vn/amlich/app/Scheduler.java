package vn.amlich.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** Hẹn giờ: cập nhật widget lúc nửa đêm và nhắc nhở hằng ngày. */
final class Scheduler {
    static final String ACTION_MIDNIGHT = "vn.amlich.app.MIDNIGHT", ACTION_NOTIFY = "vn.amlich.app.NOTIFY", ACTION_HOURLY = "vn.amlich.app.HOURLY";

    static PendingIntent pi(Context c, String action) {
        Intent i = new Intent(c, DailyReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, action.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void ensure(Context c) {
        scheduleMidnight(c);
        scheduleNotify(c);
        scheduleHourly(c);
    }

    /** Mỗi giờ: cập nhật thời tiết, thẻ đồng hồ và hình nền màn hình khóa (chỉ khi đang dùng). */
    static void scheduleHourly(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c, ACTION_HOURLY);
        if (!Prefs.lockWall(c) && !Widgets.hasKind(c, Widgets.CLOCK)) { am.cancel(p); return; }
        am.setWindow(AlarmManager.RTC, System.currentTimeMillis() + 60 * 60_000L, 10 * 60_000L, p);
    }

    /** Làm việc nặng (mạng, vẽ hình nền) trên luồng phụ rồi cập nhật widget. */
    static void refreshAsync(Context c, boolean forceLock, Runnable done) {
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            if (Prefs.lockWall(app) || Widgets.hasKind(app, Widgets.CLOCK)) {
                if (Weather.stale(app, 30 * 60_000L)) Weather.refresh(app);
            }
            Widgets.updateAll(app);
            if (Prefs.lockWall(app)) LockWallpaper.apply(app, forceLock);
            if (done != null) done.run();
        }).start();
    }

    static void scheduleMidnight(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 2); cal.set(Calendar.MILLISECOND, 0);
        am.setWindow(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), 60_000L, pi(c, ACTION_MIDNIGHT));
    }

    static void scheduleNotify(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c, ACTION_NOTIFY);
        if (!Prefs.notify(c)) { am.cancel(p); return; }
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, Prefs.notifyHour(c)); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 5000) cal.add(Calendar.DAY_OF_MONTH, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), p);
    }
}
