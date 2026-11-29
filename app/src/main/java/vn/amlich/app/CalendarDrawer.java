package vn.amlich.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Set;

/** Vẽ lưới lịch tháng (dùng cho màn hình app và ảnh widget). */
final class CalendarDrawer {
    static final String[] HEAD = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

    static final class Style {
        int text, muted, sunday, saturday, today = 0xFFE5483B, todayText = 0xFFFFFFFF, select, dot = 0xFFF2B544, dot2 = 0xFF4A90E2, lunarFirst;
        boolean shadow, showHeader = true;
    }

    static Style lightOnDark() { // chữ trắng trên nền trong suốt
        Style s = new Style();
        s.text = 0xFFFFFFFF; s.muted = 0xCCFFFFFF; s.sunday = 0xFFFF7A6B; s.saturday = 0xFF9CCBFF; s.select = 0xFFFFFFFF;
        s.lunarFirst = 0xFFFFB4A8; s.shadow = true;
        return s;
    }

    static Style darkOnLight() {
        Style s = new Style();
        s.text = 0xFF1E1A16; s.muted = 0xB31E1A16; s.sunday = 0xFFC62828; s.saturday = 0xFF2F6FB5; s.select = 0xFFC62828;
        s.lunarFirst = 0xFFC62828; s.dot = 0xFFB8862B; s.dot2 = 0xFF2F6FB5;
        return s;
    }

    final int year, month, rows, firstJd, lead;

    CalendarDrawer(int year, int month) {
        this.year = year; this.month = month;
        int first = LunarCalendar.jdFromDate(1, month, year);
        lead = ((first + 1) % 7 + 6) % 7;
        firstJd = first - lead;
        rows = (lead + Holidays.daysInMonth(month, year) + 6) / 7;
    }

    float headerH(float h, Style s) { return s.showHeader ? h * 0.1f : 0; }

    void draw(Canvas c, float w, float h, int todayJd, int selJd, Style s, Set<Integer> events, Set<Integer> device) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        float hh = headerH(h, s), cw = w / 7f, ch = (h - hh) / rows;
        float num = Math.min(ch * 0.42f, cw * 0.42f), lun = num * 0.52f;
        if (s.shadow) p.setShadowLayer(num * 0.12f, 0, num * 0.05f, 0x99000000);
        if (s.showHeader) {
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(Math.min(hh * 0.62f, num * 0.75f));
            for (int i = 0; i < 7; i++) {
                p.setColor(i == 6 ? s.sunday : i == 5 ? s.saturday : s.muted);
                c.drawText(HEAD[i], cw * i + cw / 2, hh * 0.72f, p);
            }
        }
        RectF r = new RectF();
        for (int k = 0; k < rows * 7; k++) {
            int jd = firstJd + k, col = k % 7, row = k / 7;
            DayInfo i = DayInfo.of(jd);
            boolean other = i.month != month;
            float x = cw * col, y = hh + ch * row;
            boolean today = jd == todayJd;
            if (today || jd == selJd) {
                float pad = Math.min(cw, ch) * 0.06f;
                r.set(x + pad, y + pad, x + cw - pad, y + ch - pad);
                Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
                if (today) { bg.setColor(s.today); c.drawRoundRect(r, ch * 0.22f, ch * 0.22f, bg); }
                if (jd == selJd && !today) {
                    bg.setStyle(Paint.Style.STROKE); bg.setStrokeWidth(Math.max(2, num * 0.1f)); bg.setColor(s.select);
                    c.drawRoundRect(r, ch * 0.22f, ch * 0.22f, bg);
                }
            }
            int color = today ? s.todayText : col == 6 ? s.sunday : col == 5 ? s.saturday : s.text;
            int alpha = other ? 90 : 255;
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(num);
            p.setColor(color); p.setAlpha(alpha);
            if (today) p.clearShadowLayer(); else if (s.shadow) p.setShadowLayer(num * 0.12f, 0, num * 0.05f, 0x99000000);
            float base = y + ch * 0.5f;
            c.drawText(String.valueOf(i.day), x + cw / 2, base, p);
            p.setTypeface(Typeface.DEFAULT);
            p.setTextSize(lun);
            boolean first = i.lunar.day == 1;
            p.setColor(today ? s.todayText : first ? s.lunarFirst : s.muted); p.setAlpha(alpha);
            String lt = first ? i.lunar.day + "/" + i.lunar.month : String.valueOf(i.lunar.day);
            c.drawText(lt, x + cw / 2, base + lun * 1.25f, p);
            if (!other) {
                boolean ev = events != null && events.contains(jd), dv = device != null && device.contains(jd);
                float dy = base + lun * 1.25f + lun * 0.7f, rad = Math.max(1.5f, lun * 0.2f);
                Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
                if (ev && dv) {
                    dp.setColor(s.dot); c.drawCircle(x + cw / 2 - rad * 1.4f, dy, rad, dp);
                    dp.setColor(s.dot2); c.drawCircle(x + cw / 2 + rad * 1.4f, dy, rad, dp);
                } else if (ev || dv) {
                    dp.setColor(ev ? s.dot : s.dot2); c.drawCircle(x + cw / 2, dy, rad, dp);
                }
            }
        }
    }

    /** Trả về JD tại điểm chạm, hoặc -1. */
    int hit(float x, float y, float w, float h, Style s) {
        float hh = headerH(h, s), cw = w / 7f, ch = (h - hh) / rows;
        if (y < hh || x < 0 || x >= w) return -1;
        int col = (int) (x / cw), row = (int) ((y - hh) / ch);
        if (row < 0 || row >= rows) return -1;
        return firstJd + row * 7 + col;
    }
}
