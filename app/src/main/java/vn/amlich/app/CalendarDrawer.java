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

    // ===== Kiểu lịch vạn niên: thẻ nền sáng, nổi bật trên mọi hình nền =====
    float cardHeaderH(float h) { return Math.max(h * 0.09f, 1); }

    /**
     * Vẽ lịch tháng dạng thẻ: dải tiêu đề đỏ, lưới ô, số dương đậm, ngày âm bên dưới,
     * chấm xanh ngày hoàng đạo, tên ngày lễ màu đỏ khi ô đủ cao.
     */
    void drawCard(Canvas c, float w, float h, int todayJd, int selJd, Set<Integer> events, Set<Integer> device,
                  java.util.Map<Integer, String> names, Set<Integer> offDays) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float rad = Math.min(w, h) * 0.04f;
        RectF all = new RectF(0, 0, w, h);
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(all, rad, rad, android.graphics.Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        p.setColor(0xF7FFFFFF);
        c.drawRect(all, p);
        float hh = cardHeaderH(h), cw = w / 7f, ch = (h - hh) / rows;
        p.setColor(0xFFC62828);
        c.drawRect(0, 0, w, hh, p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(Math.min(hh * 0.55f, cw * 0.3f));
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 7; i++) c.drawText(HEAD[i], cw * i + cw / 2, hh * 0.68f, p);
        float num = Math.min(ch * 0.4f, cw * 0.44f);
        boolean withNames = names != null && ch > num * 2.25f;
        if (withNames) num = Math.min(ch * 0.34f, cw * 0.42f);
        float lun = num * 0.5f, nameSize = Math.max(num * 0.32f, 1);
        Paint grid = new Paint();
        grid.setColor(0x1F000000);
        grid.setStrokeWidth(Math.max(1, w / 400f));
        for (int r = 1; r < rows; r++) c.drawLine(0, hh + ch * r, w, hh + ch * r, grid);
        for (int k = 1; k < 7; k++) c.drawLine(cw * k, hh, cw * k, h, grid);
        RectF cell = new RectF();
        for (int k = 0; k < rows * 7; k++) {
            int jd = firstJd + k, col = k % 7, row = k / 7;
            DayInfo i = DayInfo.of(jd);
            boolean other = i.month != month, today = jd == todayJd;
            float x = cw * col, y = hh + ch * row;
            cell.set(x, y, x + cw, y + ch);
            if (today) {
                Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
                t.setColor(0xFFFFE3C2); c.drawRect(cell, t);
                t.setStyle(Paint.Style.STROKE); t.setStrokeWidth(Math.max(2, num * 0.08f)); t.setColor(0xFFE5A04B);
                c.drawRect(cell.left + 1, cell.top + 1, cell.right - 1, cell.bottom - 1, t);
            } else if (jd == selJd) {
                Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
                t.setStyle(Paint.Style.STROKE); t.setStrokeWidth(Math.max(2, num * 0.08f)); t.setColor(0xFFC62828);
                c.drawRect(cell.left + 1, cell.top + 1, cell.right - 1, cell.bottom - 1, t);
            }
            int alpha = other ? 80 : 255;
            boolean off = offDays != null && offDays.contains(jd);
            int color = col == 6 || off ? 0xFFC62828 : col == 5 ? 0xFF1E7F45 : 0xFF1E1A16;
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(num);
            p.setColor(color); p.setAlpha(alpha);
            float base = y + (withNames ? ch * 0.38f : ch * 0.47f) + num * 0.35f;
            c.drawText(String.valueOf(i.day), x + cw / 2, base, p);
            if (i.hoangDao && !other) {
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                d.setColor(0xFF2E9E4F);
                c.drawCircle(x + cw * 0.84f, y + ch * 0.16f, Math.max(1.5f, num * 0.1f), d);
            }
            boolean first = i.lunar.day == 1;
            p.setTypeface(first ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setTextSize(lun);
            p.setColor(first ? 0xFFC62828 : 0xFF6B5A48); p.setAlpha(alpha);
            float lunY = base + lun * 1.25f;
            c.drawText(first ? i.lunar.day + "/" + i.lunar.month : String.valueOf(i.lunar.day), x + cw / 2, lunY, p);
            if (other) continue;
            String nm = withNames ? names.get(jd) : null;
            if (nm != null) {
                p.setTypeface(Typeface.DEFAULT);
                p.setTextSize(nameSize);
                p.setColor(0xFFC62828);
                c.drawText(ellipsize(p, nm, cw - nameSize * 0.6f), x + cw / 2, Math.min(y + ch - nameSize * 0.45f, lunY + nameSize * 1.5f), p);
            } else {
                boolean ev = events != null && events.contains(jd), dv = device != null && device.contains(jd);
                float dy = lunY + lun * 0.65f, r = Math.max(1.5f, lun * 0.2f);
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                if (ev && dv) {
                    d.setColor(0xFFD08A00); c.drawCircle(x + cw / 2 - r * 1.4f, dy, r, d);
                    d.setColor(0xFF2F6FB5); c.drawCircle(x + cw / 2 + r * 1.4f, dy, r, d);
                } else if (ev || dv) {
                    d.setColor(ev ? 0xFFD08A00 : 0xFF2F6FB5); c.drawCircle(x + cw / 2, dy, r, d);
                }
            }
        }
        c.restore();
    }

    /** Lịch tháng thu nhỏ cho thẻ 4x2: số to, không ghi ngày âm, hôm nay tô đỏ, chấm xanh hoàng đạo. */
    void drawMini(Canvas c, float w, float h, int todayJd, Set<Integer> events, Set<Integer> offDays) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float rad = Math.min(w, h) * 0.07f;
        RectF all = new RectF(0, 0, w, h);
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(all, rad, rad, android.graphics.Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        p.setColor(0xF2FFFFFF);
        c.drawRect(all, p);
        float hh = h * 0.15f, cw = w / 7f, ch = (h - hh) / rows;
        p.setColor(0xFFC62828);
        c.drawRect(0, 0, w, hh, p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(Math.min(hh * 0.6f, cw * 0.36f));
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 7; i++) c.drawText(HEAD[i], cw * i + cw / 2, hh * 0.7f, p);
        float num = Math.min(ch * 0.66f, cw * 0.5f);
        p.setTextSize(num);
        for (int k = 0; k < rows * 7; k++) {
            int jd = firstJd + k, col = k % 7, row = k / 7;
            DayInfo i = DayInfo.of(jd);
            boolean other = i.month != month, today = jd == todayJd;
            float x = cw * col, y = hh + ch * row, cx = x + cw / 2, cy = y + ch / 2;
            if (today) {
                Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
                t.setColor(0xFFE5483B);
                float r = Math.min(cw, ch) * 0.47f;
                c.drawRoundRect(new RectF(cx - r * 1.1f, cy - r, cx + r * 1.1f, cy + r), r * 0.5f, r * 0.5f, t);
            }
            boolean off = offDays != null && offDays.contains(jd);
            int color = today ? 0xFFFFFFFF : col == 6 || off ? 0xFFC62828 : col == 5 ? 0xFF1E7F45 : 0xFF1E1A16;
            p.setColor(color);
            p.setAlpha(other ? 70 : 255);
            c.drawText(String.valueOf(i.day), cx, cy + num * 0.36f, p);
            if (!other && !today) {
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                if (i.hoangDao) { d.setColor(0xFF2E9E4F); c.drawCircle(x + cw * 0.86f, y + ch * 0.22f, Math.max(1.5f, num * 0.1f), d); }
                if (events != null && events.contains(jd)) { d.setColor(0xFFD08A00); c.drawCircle(cx, y + ch * 0.93f, Math.max(1.5f, num * 0.09f), d); }
            }
        }
        c.restore();
    }

    static String ellipsize(Paint p, String s, float max) {
        if (p.measureText(s) <= max) return s;
        while (s.length() > 1 && p.measureText(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s.trim() + "…";
    }

    int hitCard(float x, float y, float w, float h) {
        float hh = cardHeaderH(h), cw = w / 7f, ch = (h - hh) / rows;
        if (y < hh || x < 0 || x >= w) return -1;
        int col = (int) (x / cw), row = (int) ((y - hh) / ch);
        if (row < 0 || row >= rows) return -1;
        return firstJd + row * 7 + col;
    }

    /** Tên ngày lễ, sự kiện để in trong ô và các ngày nghỉ lễ của tháng. */
    static java.util.Map<Integer, String> names(int from, int to, java.util.List<Holidays.Event> list, Set<Integer> offOut) {
        java.util.Map<Integer, String> m = new java.util.HashMap<>();
        for (int j = from; j <= to; j++) {
            for (Holidays.Event e : Holidays.on(j, list)) {
                if (!m.containsKey(j)) m.put(j, e.name);
                if (e.dayOff && offOut != null) offOut.add(j);
            }
        }
        return m;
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
