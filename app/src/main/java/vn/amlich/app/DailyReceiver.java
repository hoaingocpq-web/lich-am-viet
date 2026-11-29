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
        } else if (Scheduler.ACTION_HOURLY.equals(a)) {
            Scheduler.scheduleHourly(c);
            final PendingResult pr = goAsync();
            Scheduler.refreshAsync(c, false, pr::finish);
        } else { // khởi động máy, đổi giờ, cập nhật app
            Prefs.migrate(c);
            Scheduler.ensure(c);
            Widgets.updateAll(c);
            Notifier.lockScreen(c);
            Shortcuts.publishDynamic(c);
        }
    }
}
