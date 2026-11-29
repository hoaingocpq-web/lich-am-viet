package vn.amlich.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Vẽ pha trăng: trăng đầu tháng sáng bên phải, cuối tháng sáng bên trái. */
final class MoonDrawer {
    private static final float[][] CRATERS = {{-.36f, -.28f, .18f}, {.24f, -.44f, .12f}, {.4f, .16f, .22f}, {-.16f, .36f, .14f},
            {-.52f, .2f, .1f}, {.08f, .04f, .08f}, {.56f, -.12f, .08f}, {-.28f, -.6f, .08f}};

    static Bitmap bitmap(int size, double angle, boolean big) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        draw(new Canvas(b), size / 2f, size / 2f, size * (big ? 0.44f : 0.48f), angle, big);
        return b;
    }

    static void draw(Canvas c, float cx, float cy, float r, double angle, boolean big) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        double illum = (1 - Math.cos(angle)) / 2;
        if (big) {
            p.setShader(new RadialGradient(cx, cy, r * 1.13f, new int[]{Color.argb((int) (illum * 90), 247, 235, 192), Color.TRANSPARENT},
                    new float[]{0.86f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r * 1.13f, p);
            p.setShader(null);
        }
        p.setColor(big ? 0xFF2C3240 : 0xFF3A4050);
        c.drawCircle(cx, cy, r, p);
        double f = angle / (2 * Math.PI);
        if (f < 0.008 || f > 0.992) return;

        boolean waxing = angle < Math.PI;
        double a = waxing ? angle : 2 * Math.PI - angle;
        float rc = (float) (r * Math.cos(a));
        Path path = new Path();
        RectF circle = new RectF(cx - r, cy - r, cx + r, cy + r);
        path.arcTo(circle, -90, 180, true);
        float rx = Math.max(Math.abs(rc), 0.5f);
        RectF ell = new RectF(cx - rx, cy - r, cx + rx, cy + r);
        path.arcTo(ell, 90, rc > 0 ? -180 : 180, false);
        path.close();

        c.save();
        if (!waxing) c.scale(-1, 1, cx, cy);
        c.clipPath(path);
        if (!waxing) c.scale(-1, 1, cx, cy);
        p.setShader(new RadialGradient(cx - r * 0.25f, cy - r * 0.25f, r * 1.6f,
                new int[]{0xFFFFFBEA, 0xFFF1E8CF, 0xFFCFC4A6}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        if (big) {
            p.setColor(0x8CC9C1AE);
            for (float[] k : CRATERS) c.drawCircle(cx + k[0] * r, cy + k[1] * r, k[2] * r, p);
            p.setColor(0x80D3CBB8);
            c.drawOval(new RectF(cx - .56f * r, cy - .44f * r, cx + .32f * r, cy + .2f * r), p);
        }
        c.restore();
    }
}
