package vn.amlich.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class DailyReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction() == null ? "" : i.getAction();
        if (Scheduler.ACTION_NOTIFY.equals(a)) {
            Notifier.post(c, false);
            Scheduler.scheduleNotify(c);
            Widgets.updateAll(c);
        } else if (Scheduler.ACTION_MIDNIGHT.equals(a)) {
            Notifier.lockScreen(c);
            Scheduler.scheduleMidnight(c);
            final PendingResult pr = goAsync();
            Scheduler.refreshAsync(c, false, pr::finish);
        } else if (Weather.ACTION_MOVED.equals(a)) {
            android.location.Location l = i.getParcelableExtra(android.location.LocationManager.KEY_LOCATION_CHANGED);
            if (l != null && Prefs.weatherCity(c).isEmpty() && Weather.movedFar(c, l)) {
                final PendingResult pr = goAsync();
                new Thread(() -> {
                    Weather.refresh(c, l);
                    Widgets.updateAll(c);
                    if (Prefs.lockWall(c)) LockWallpaper.apply(c, false);
                    pr.finish();
                }).start();
            }
        } else if (Scheduler.ACTION_HOURLY.equals(a)) {
            Scheduler.scheduleHourly(c);
            final PendingResult pr = goAsync();
            Scheduler.refreshAsync(c, false, pr::finish);
        } else { // khởi động máy, đổi giờ, cập nhật app
            Prefs.migrate(c);
            Prefs.migrate3(c, android.appwidget.AppWidgetManager.getInstance(c).getAppWidgetIds(new android.content.ComponentName(c, ClockWidget.class)));
            Scheduler.ensure(c);
            Weather.registerMove(c);
            Widgets.updateAll(c);
            Notifier.lockScreen(c);
            Shortcuts.publishDynamic(c);
        }
    }
}
