package vn.amlich.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

public abstract class BaseWidget extends AppWidgetProvider {
    abstract int kind();

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) Widgets.update(c, m, id, kind());
        Scheduler.ensure(c);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) {
        Widgets.update(c, m, id, kind());
    }

    @Override public void onDeleted(Context c, int[] ids) {
        for (int id : ids) Prefs.removeWidget(c, id);
    }

    @Override public void onEnabled(Context c) {
        Scheduler.ensure(c);
        if (kind() == Widgets.CLOCK) Scheduler.refreshAsync(c, false, null);
    }
}
