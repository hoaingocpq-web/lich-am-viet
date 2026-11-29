package vn.amlich.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/** Màn hình trong suốt mở khi bấm nút ⟳ trên thẻ: lấy vị trí mới, cập nhật thời tiết rồi tự đóng. */
public class RefreshActivity extends Activity {
    private boolean done;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!Weather.hasLocationPermission(this) && Prefs.weatherCity(this).isEmpty()) {
            startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_TOOLS)
                    .putExtra(MainActivity.EXTRA_TOOL, "settings").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            Toast.makeText(this, "Hãy cho phép Vị trí để cập nhật thời tiết", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        Toast.makeText(this, "Đang cập nhật vị trí…", Toast.LENGTH_SHORT).show();
        Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(this::finishOnce, 15000);
        Runnable after = () -> {
            boolean ok = Weather.load(this).ok && !Weather.stale(this, 60_000L);
            Widgets.updateAll(this);
            if (Prefs.lockWall(this)) LockWallpaper.apply(this, false);
            h.post(() -> {
                Weather.Data w = Weather.load(this);
                Toast.makeText(this, ok ? "Đã cập nhật: " + w.place + " · " + w.temp + "°" : "Chưa lấy được thời tiết. Kiểm tra mạng và Vị trí.", Toast.LENGTH_SHORT).show();
                finishOnce();
            });
        };
        if (Prefs.weatherCity(this).isEmpty()) Weather.requestFresh(this, after);
        else new Thread(() -> { Weather.refresh(this); after.run(); }).start();
    }

    private void finishOnce() {
        if (done) return;
        done = true;
        finish();
        overridePendingTransition(0, 0);
    }
}
