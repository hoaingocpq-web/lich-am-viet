package vn.amlich.app;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Hình nền màn hình khóa có lịch: ảnh người dùng chọn + thẻ ngày, thời tiết + lịch tháng + slogan. */
final class LockWallpaper {
    static File photo(Context c) { return new File(c.getFilesDir(), "lock_bg.jpg"); }

    static boolean savePhoto(Context c, Uri u) {
        try (InputStream in = c.getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(photo(c))) {
            if (in == null) return false;
            byte[] buf = new byte[16384]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return true;
        } catch (Exception e) { return false; }
    }

    static void clearPhoto(Context c) { //noinspection ResultOfMethodCallIgnored
        photo(c).delete(); }

    static int[] screenSize(Context c) {
        DisplayMetrics dm = new DisplayMetrics();
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null) wm.getDefaultDisplay().getRealMetrics(dm); else dm = c.getResources().getDisplayMetrics();
        int w = Math.min(dm.widthPixels, dm.heightPixels), h = Math.max(dm.widthPixels, dm.heightPixels);
        if (w > 1440) { h = h * 1440 / w; w = 1440; }
        return new int[]{w, h};
    }

    static Bitmap render(Context c, int W, int H) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        Bitmap ph = decode(photo(c), W, H);
        if (ph != null) {
            float s = Math.max(W / (float) ph.getWidth(), H / (float) ph.getHeight());
            float dw = ph.getWidth() * s, dh = ph.getHeight() * s;
            cv.drawBitmap(ph, null, new RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), p);
            ph.recycle();
        } else {
            p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF8FB8D8, 0xFFB9CFDF, 0xFFA79A86, 0xFF55606A},
                    new float[]{0f, 0.35f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, W, H, p);
        }
        p.setShader(new LinearGradient(0, H * 0.24f, 0, H * 0.5f, 0x00000000, 0x8C000000, Shader.TileMode.CLAMP));
        cv.drawRect(0, H * 0.24f, W, H, p);
        p.setShader(null);

        int t = DayInfo.todayJd();
        DayInfo i = DayInfo.of(t);
        float m = W * 0.045f, cw = W - 2 * m, y = H * 0.27f;
        float ch = cw / 2.4f;
        infoCard(c, cv, m, y, cw, ch, i, t);
        y += ch + W * 0.03f;

        float slogH = W * 0.09f;
        float calH = Math.min(cw * 0.92f, H * 0.9f - y - slogH);
        if (calH > cw * 0.4f) {
            cv.save();
            cv.translate(m, y);
            int from = LunarCalendar.jdFromDate(1, i.month, i.year), to = from + Holidays.daysInMonth(i.month, i.year) - 1;
            java.util.Set<Integer> off = new java.util.HashSet<>(), dv = new java.util.HashSet<>();
            java.util.Map<Integer, String> names = CalendarDrawer.names(from, to, EventSource.all(c), off);
            for (DeviceCalendar.Ev e : Widgets.device(c, from, to)) dv.add(e.jd);
            new CalendarDrawer(i.year, i.month).drawCard(cv, cw, calH, t, -1, names.keySet(), dv, null, off, false);
            cv.restore();
            y += calH;
        }
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setColor(0xFFFFFFFF);
        sp.setTextAlign(Paint.Align.CENTER);
        sp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        sp.setTextSize(W * 0.036f);
        sp.setShadowLayer(W * 0.008f, 0, W * 0.002f, 0xE6000000);
        cv.drawText(CalendarDrawer.ellipsize(sp, "“ " + Slogans.forDay(t, Prefs.slogan(c)), cw), W / 2f, y + slogH * 0.62f, sp);
        return b;
    }

    /** Thẻ trắng: bên trái ngày lớn, thứ, trăng + âm lịch; bên phải thời tiết và đếm ngày tới Tết. */
    static void infoCard(Context c, Canvas cv, float x, float y, float w, float h, DayInfo i, int t) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xF5FFFFFF);
        cv.drawRoundRect(new RectF(x, y, x + w, y + h), h * 0.13f, h * 0.13f, p);
        float lw = w * 0.4f;
        p.setColor(0x1F000000);
        p.setStrokeWidth(Math.max(1, w / 400f));
        cv.drawLine(x + lw, y + h * 0.1f, x + lw, y + h * 0.9f, p);

        // Bên trái
        float cx = x + lw / 2;
        Typeface cond = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
        d.setTypeface(cond);
        d.setTextSize(h * 0.36f);
        String dd = DayInfo.pad(i.day), mm = "/" + DayInfo.pad(i.month);
        float wDd = d.measureText(dd), wMm = d.measureText(mm), sx = cx - (wDd + wMm) / 2;
        d.setColor(0xFF111111);
        cv.drawText(dd, sx, y + h * 0.43f, d);
        d.setColor(0xFFFF7A1A);
        cv.drawText(mm, sx + wDd, y + h * 0.43f, d);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setTextAlign(Paint.Align.CENTER);
        s.setTypeface(Typeface.DEFAULT_BOLD);
        s.setTextSize(h * 0.1f);
        s.setColor(0xFF111111);
        cv.drawText(DayInfo.WEEKDAY[i.weekday], cx, y + h * 0.6f, s);
        String lun = "Âm lịch " + i.lunar.day + "/" + i.lunar.month;
        s.setColor(0xFFD23A2E);
        s.setTextSize(h * 0.095f);
        float ms = h * 0.14f, lt = s.measureText(lun), lx = cx - (ms + h * 0.03f + lt) / 2;
        MoonDrawer.draw(cv, lx + ms / 2, y + h * 0.78f, ms * 0.46f, i.moon().angle, true);
        s.setTextAlign(Paint.Align.LEFT);
        cv.drawText(lun, lx + ms + h * 0.03f, y + h * 0.815f, s);

        // Bên phải
        float rx = x + lw + w * 0.04f, rw = w - lw - w * 0.08f;
        Weather.Data wd = Weather.load(c);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setTextSize(h * 0.09f);
        g.setColor(0xFF5E5A55);
        g.setTypeface(Typeface.DEFAULT);
        int tet = Holidays.nextTet(t);
        if (wd.ok) {
            Paint pl = new Paint(g);
            pl.setTypeface(Typeface.DEFAULT_BOLD);
            pl.setColor(0xFF111111);
            String lohi = wd.lo + "°/" + wd.hi + "°";
            float lohiW = g.measureText(lohi);
            cv.drawText(CalendarDrawer.ellipsize(pl, "📍 " + wd.place, rw - lohiW - h * 0.05f), rx, y + h * 0.2f, pl);
            cv.drawText(lohi, rx + rw - lohiW, y + h * 0.2f, g);
            Paint ic = new Paint(Paint.ANTI_ALIAS_FLAG);
            ic.setTextSize(h * 0.2f);
            cv.drawText(Weather.icon(wd.code), rx, y + h * 0.47f, ic);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setTypeface(Typeface.DEFAULT_BOLD);
            tp.setTextSize(h * 0.27f);
            tp.setColor(0xFF111111);
            float tx = rx + ic.measureText(Weather.icon(wd.code)) + h * 0.04f;
            String temp = wd.temp + "°";
            cv.drawText(temp, tx, y + h * 0.49f, tp);
            cv.drawText(Weather.desc(wd.code), tx + tp.measureText(temp) + h * 0.04f, y + h * 0.45f, g);
            String[] wn = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
            Paint f = new Paint(g);
            f.setTextSize(h * 0.075f);
            cv.drawText(wn[(i.weekday + 1) % 7] + " " + Weather.icon(wd.fCode[0]) + " " + wd.fLo[0] + "°/" + wd.fHi[0] + "°    "
                    + wn[(i.weekday + 2) % 7] + " " + Weather.icon(wd.fCode[1]) + " " + wd.fLo[1] + "°/" + wd.fHi[1] + "°", rx, y + h * 0.64f, f);
        } else {
            Paint pl = new Paint(g);
            pl.setTypeface(Typeface.DEFAULT_BOLD);
            pl.setColor(0xFF111111);
            cv.drawText(CalendarDrawer.ellipsize(pl, Slogans.greeting(c), rw), rx, y + h * 0.25f, pl);
            cv.drawText(CalendarDrawer.ellipsize(g, "Bật Vị trí trong app để xem thời tiết", rw), rx, y + h * 0.45f, g);
        }
        Paint ln = new Paint();
        ln.setColor(0x1F000000);
        ln.setStrokeWidth(Math.max(1, w / 400f));
        cv.drawLine(rx, y + h * 0.73f, rx + rw, y + h * 0.73f, ln);
        Paint tl = new Paint(g);
        tl.setTextSize(h * 0.085f);
        String a = i.canChiYear + " · Tết còn ";
        cv.drawText(a, rx, y + h * 0.87f, tl);
        Paint tn = new Paint(tl);
        tn.setColor(0xFFD23A2E);
        tn.setTypeface(Typeface.DEFAULT_BOLD);
        String n = String.valueOf(tet - t);
        float ax = rx + tl.measureText(a);
        cv.drawText(n, ax, y + h * 0.87f, tn);
        cv.drawText(" ngày", ax + tn.measureText(n), y + h * 0.87f, tl);
    }

    static Bitmap decode(File f, int W, int H) {
        if (!f.exists()) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int s = 1;
        while (o.outWidth / (s * 2) >= W && o.outHeight / (s * 2) >= H) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
    }

    /** Vẽ và đặt làm hình nền màn hình khóa. Bỏ qua nếu nội dung không đổi. Gọi trên luồng phụ. */
    static boolean apply(Context c, boolean force) {
        try {
            Weather.Data w = Weather.load(c);
            String sig = DayInfo.todayJd() + "|" + w.temp + "|" + w.code + "|" + w.place + "|" + photo(c).lastModified() + "|" + Prefs.slogan(c);
            if (!force && sig.equals(Prefs.sp(c).getString("lockSig", ""))) return true;
            int[] sz = screenSize(c);
            Bitmap b = render(c, sz[0], sz[1]);
            WallpaperManager.getInstance(c).setBitmap(b, null, true, WallpaperManager.FLAG_LOCK);
            b.recycle();
            Prefs.sp(c).edit().putString("lockSig", sig).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
