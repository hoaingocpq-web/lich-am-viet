package vn.amlich.app;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import java.util.Locale;

/** Thời tiết từ Open-Meteo (miễn phí, không cần khóa), theo vị trí điện thoại hoặc tên nơi người dùng nhập. */
final class Weather {
    static final class Data {
        boolean ok; String place = ""; int temp, code, lo, hi; int[] fCode = new int[2], fLo = new int[2], fHi = new int[2]; long at;
    }

    static boolean hasLocationPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    static Data load(Context c) {
        SharedPreferences p = Prefs.sp(c);
        Data d = new Data();
        d.ok = p.getBoolean("w_ok", false);
        d.place = p.getString("w_place", "");
        d.temp = p.getInt("w_t", 0); d.code = p.getInt("w_c", 0); d.lo = p.getInt("w_lo", 0); d.hi = p.getInt("w_hi", 0);
        for (int i = 0; i < 2; i++) { d.fCode[i] = p.getInt("w_fc" + i, 0); d.fLo[i] = p.getInt("w_fl" + i, 0); d.fHi[i] = p.getInt("w_fh" + i, 0); }
        d.at = p.getLong("w_at", 0);
        return d;
    }

    static boolean stale(Context c, long maxAgeMs) { return System.currentTimeMillis() - load(c).at > maxAgeMs; }

    /** Gọi trên luồng phụ. Trả về true nếu cập nhật được. */
    static boolean refresh(Context c) { return refresh(c, null); }

    static boolean refresh(Context c, Location fresh) {
        try {
            double lat, lon;
            String place;
            String city = Prefs.weatherCity(c).trim();
            if (!city.isEmpty()) {
                JSONObject g = json("https://geocoding-api.open-meteo.com/v1/search?count=1&language=vi&name=" + URLEncoder.encode(city, "UTF-8"));
                JSONArray r = g.optJSONArray("results");
                if (r == null || r.length() == 0) return false;
                JSONObject f = r.getJSONObject(0);
                lat = f.getDouble("latitude"); lon = f.getDouble("longitude");
                place = f.optString("name", city);
            } else {
                Location loc = fresh != null ? fresh : lastLocation(c);
                if (loc == null) return false;
                lat = loc.getLatitude(); lon = loc.getLongitude();
                place = placeName(c, lat, lon);
                Prefs.sp(c).edit().putFloat("w_lat", (float) lat).putFloat("w_lon", (float) lon).apply();
            }
            JSONObject w = json(String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=3", lat, lon));
            JSONObject cur = w.getJSONObject("current");
            JSONObject daily = w.getJSONObject("daily");
            JSONArray dc = daily.getJSONArray("weather_code"), mx = daily.getJSONArray("temperature_2m_max"), mn = daily.getJSONArray("temperature_2m_min");
            SharedPreferences.Editor e = Prefs.sp(c).edit();
            e.putBoolean("w_ok", true).putString("w_place", place)
                    .putInt("w_t", (int) Math.round(cur.getDouble("temperature_2m"))).putInt("w_c", cur.getInt("weather_code"))
                    .putInt("w_lo", (int) Math.round(mn.getDouble(0))).putInt("w_hi", (int) Math.round(mx.getDouble(0)));
            for (int i = 0; i < 2; i++) {
                e.putInt("w_fc" + i, dc.getInt(i + 1)).putInt("w_fl" + i, (int) Math.round(mn.getDouble(i + 1))).putInt("w_fh" + i, (int) Math.round(mx.getDouble(i + 1)));
            }
            e.putLong("w_at", System.currentTimeMillis()).apply();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    @SuppressWarnings("MissingPermission")
    static Location lastLocation(Context c) {
        if (!hasLocationPermission(c)) return null;
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        Location best = null;
        for (String prov : new String[]{"fused", LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(prov);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (Exception ignored) {}
        }
        return best;
    }

    /** Nhà cung cấp vị trí: "fused" là dịch vụ vị trí Google (như Google Maps), không có thì dùng mạng. */
    static String bestProvider(LocationManager lm) {
        java.util.List<String> all = lm.getAllProviders();
        if (android.os.Build.VERSION.SDK_INT >= 31 && all.contains("fused") && lm.isProviderEnabled("fused")) return "fused";
        if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return LocationManager.NETWORK_PROVIDER;
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) return LocationManager.GPS_PROVIDER;
        return null;
    }

    /** Xin một vị trí mới rồi cập nhật thời tiết (done chạy trên luồng phụ). */
    @SuppressWarnings("MissingPermission")
    static void requestFresh(Context c, Runnable done) {
        final Context app = c.getApplicationContext();
        if (!hasLocationPermission(app)) { new Thread(() -> { refresh(app); if (done != null) done.run(); }).start(); return; }
        LocationManager lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
        String prov = lm == null ? null : bestProvider(lm);
        if (prov == null) { new Thread(() -> { refresh(app); if (done != null) done.run(); }).start(); return; }
        final boolean[] fired = {false};
        java.util.function.Consumer<Location> go = l -> {
            synchronized (fired) { if (fired[0]) return; fired[0] = true; }
            new Thread(() -> { refresh(app, l); if (done != null) done.run(); }).start();
        };
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> go.accept(null), 10000);
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(prov, null, app.getMainExecutor(), go::accept);
            } else {
                lm.requestSingleUpdate(prov, new android.location.LocationListener() {
                    @Override public void onLocationChanged(Location l) { go.accept(l); }
                    @Override public void onStatusChanged(String p, int s, android.os.Bundle b) {}
                    @Override public void onProviderEnabled(String p) {}
                    @Override public void onProviderDisabled(String p) {}
                }, android.os.Looper.getMainLooper());
            }
        } catch (Exception e) {
            go.accept(null);
        }
    }

    // ---------- Tự cập nhật khi di chuyển ----------
    static final String ACTION_MOVED = "vn.amlich.app.MOVED";

    static android.app.PendingIntent movePi(Context c) {
        Intent i = new Intent(c, DailyReceiver.class).setAction(ACTION_MOVED);
        int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? android.app.PendingIntent.FLAG_MUTABLE : 0);
        return android.app.PendingIntent.getBroadcast(c, 77, i, flags);
    }

    static boolean hasBackground(Context c) {
        return android.os.Build.VERSION.SDK_INT < 29
                || c.checkSelfPermission("android.permission.ACCESS_BACKGROUND_LOCATION") == PackageManager.PERMISSION_GRANTED;
    }

    /** Đăng ký nhận vị trí khi điện thoại di chuyển xa (dùng chung vị trí các app khác đã lấy, ít hao pin). */
    @SuppressWarnings("MissingPermission")
    static void registerMove(Context c) {
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        android.app.PendingIntent pi = movePi(c);
        lm.removeUpdates(pi);
        if (!Prefs.autoMove(c) || !hasLocationPermission(c) || !hasBackground(c)) return;
        try {
            lm.requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, 10 * 60_000L, 1500f, pi);
            String p = bestProvider(lm);
            if (p != null && !p.equals(LocationManager.GPS_PROVIDER)) lm.requestLocationUpdates(p, 30 * 60_000L, 2000f, pi);
        } catch (Exception ignored) {}
    }

    /** Có đi xa hơn 2 km so với nơi lấy thời tiết lần trước không. */
    static boolean movedFar(Context c, Location l) {
        if (l == null) return false;
        SharedPreferences p = Prefs.sp(c);
        if (!p.contains("w_lat")) return true;
        float[] d = new float[1];
        Location.distanceBetween(p.getFloat("w_lat", 0), p.getFloat("w_lon", 0), l.getLatitude(), l.getLongitude(), d);
        return d[0] > 2000;
    }

    @SuppressWarnings("deprecation")
    static String placeName(Context c, double lat, double lon) {
        try {
            List<Address> a = new Geocoder(c, new Locale("vi", "VN")).getFromLocation(lat, lon, 1);
            if (a != null && !a.isEmpty()) {
                Address x = a.get(0);
                if (x.getSubAdminArea() != null) return shorten(x.getSubAdminArea());
                if (x.getLocality() != null) return shorten(x.getLocality());
                if (x.getAdminArea() != null) return shorten(x.getAdminArea());
            }
        } catch (Exception ignored) {}
        return "Vị trí của bạn";
    }

    /** Rút gọn tên nơi cho vừa thẻ: "Thành phố Hồ Chí Minh" → "TP.HCM". */
    static String shorten(String n) {
        String t = n.trim();
        String low = t.toLowerCase();
        if (low.contains("hồ chí minh") || low.contains("ho chi minh")) return t.toLowerCase().startsWith("quận") || low.startsWith("huyện") ? t : "TP.HCM";
        if (low.startsWith("thành phố ")) t = "TP. " + t.substring(10);
        else if (low.startsWith("thị xã ")) t = "TX. " + t.substring(7);
        else if (low.startsWith("tỉnh ")) t = t.substring(5);
        else if (low.startsWith("city of ")) t = t.substring(8);
        return t;
    }

    static JSONObject json(String u) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(u).openConnection();
        con.setConnectTimeout(10000); con.setReadTimeout(10000);
        con.setRequestProperty("User-Agent", "LichAmViet-Android");
        try (InputStream in = con.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return new JSONObject(bo.toString("UTF-8"));
        } finally { con.disconnect(); }
    }

    /** Mã thời tiết WMO → biểu tượng và mô tả tiếng Việt. */
    static String icon(int code) {
        if (code == 0) return "☀️";
        if (code == 1) return "🌤️";
        if (code == 2) return "⛅";
        if (code == 3) return "☁️";
        if (code == 45 || code == 48) return "🌫️";
        if (code >= 51 && code <= 57) return "🌦️";
        if (code >= 61 && code <= 67) return "🌧️";
        if (code >= 71 && code <= 77) return "❄️";
        if (code >= 80 && code <= 82) return "🌦️";
        if (code >= 95) return "⛈️";
        return "☁️";
    }

    static String desc(int code) {
        if (code == 0) return "Trời quang";
        if (code == 1) return "Ít mây";
        if (code == 2) return "Có mây";
        if (code == 3) return "Âm u";
        if (code == 45 || code == 48) return "Sương mù";
        if (code >= 51 && code <= 57) return "Mưa phùn";
        if (code >= 61 && code <= 67) return "Mưa";
        if (code >= 71 && code <= 77) return "Tuyết";
        if (code >= 80 && code <= 82) return "Mưa rào";
        if (code >= 95) return "Dông";
        return "Có mây";
    }
}
