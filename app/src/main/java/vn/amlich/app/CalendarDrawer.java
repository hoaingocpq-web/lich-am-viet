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

    // ===== Kiểu lịch kính (giống lịch Samsung) kèm âm lịch =====
    static final int WK = 0xFF1F5FA8, T7 = 0xFF1E7F45, CN = 0xFFD23A2E, INK = 0xFF141414, LUNAR = 0xFF7A7068;
    /** Bảng màu: chữ tối trên kính sáng, hoặc chữ trắng trên nền trong như thư mục. */
    static final class Pal {
        final boolean light; final int wk, t7, cn, ink, lunar, red;
        Pal(boolean onDark) {
            light = onDark;
            wk = onDark ? 0xFFA9D1FF : WK; t7 = onDark ? 0xFF9BEBB4 : T7; cn = onDark ? 0xFFFF9C8F : CN;
            ink = onDark ? 0xFFFFFFFF : INK; lunar = onDark ? 0xC7FFFFFF : LUNAR; red = onDark ? 0xFFFFB3A6 : CN;
        }
        void shadow(Paint p, float size) { if (light) p.setShadowLayer(size * 0.12f, 0, size * 0.05f, 0x99000000); else p.clearShadowLayer(); }
    }

    float titleH(float h, boolean mini) { return h * (mini ? 0.15f : 0.085f); }
    float headH(float h, boolean mini) { return h * (mini ? 0.115f : 0.065f); }

    /** Nền kính trong: sáng ở trên, trong hơn ở dưới, viền sáng. */
    static void glass(Canvas c, float w, float h, float rad, boolean onDark) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF(0.75f, 0.75f, w - 0.75f, h - 0.75f);
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, h, onDark ? 0x1FFFFFFF : 0xC0FFFFFF, onDark ? 0x0AFFFFFF : 0x80FFFFFF,
                android.graphics.Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, w / 300f));
        p.setColor(onDark ? 0x59FFFFFF : 0xE6FFFFFF);
        c.drawRoundRect(r, rad, rad, p);
    }

    /** Tiêu đề: trái đậm, phải đỏ. */
    static void title(Canvas c, float x, float y, float w, float size, String left, String right, Pal pal) {
        Paint l = new Paint(Paint.ANTI_ALIAS_FLAG);
        l.setTypeface(Typeface.DEFAULT_BOLD);
        l.setTextSize(size);
        l.setColor(pal.ink);
        pal.shadow(l, size);
        float lw = l.measureText(left);
        c.drawText(left, x, y, l);
        Paint r = new Paint(l);
        r.setColor(pal.red);
        r.setTextSize(size * 0.82f);
        r.setTextAlign(Paint.Align.RIGHT);
        String rt = ellipsize(r, right, w - lw - size);
        c.drawText(rt, x + w, y, r);
    }

    void header(Canvas c, float x0, float y, float cw, float size, Pal pal) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(size);
        pal.shadow(p, size);
        for (int i = 0; i < 7; i++) {
            p.setColor(i == 6 ? pal.cn : i == 5 ? pal.t7 : pal.wk);
            c.drawText(HEAD[i], x0 + cw * i + cw / 2, y, p);
        }
    }

    /** Ô hôm nay: vuông bo góc tô đỏ, viền trắng, đổ bóng. */
    static void todayBox(Canvas c, float cx, float cy, float bw, float bh) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF(cx - bw / 2, cy - bh / 2, cx + bw / 2, cy + bh / 2);
        float rad = Math.min(bw, bh) * 0.24f;
        p.setColor(0xFFC62828);
        p.setShadowLayer(bh * 0.12f, 0, bh * 0.05f, 0x8CC62828);
        c.drawRoundRect(r, rad, rad, p);
        p.clearShadowLayer();
        p.setShader(new android.graphics.LinearGradient(0, r.top, 0, r.bottom, 0xFFF25E4F, 0xFFC62828, android.graphics.Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, bh * 0.06f));
        p.setColor(0xE6FFFFFF);
        c.drawRoundRect(r, rad, rad, p);
    }

    String lunarMonthsText() {
        int first = LunarCalendar.jdFromDate(1, month, year), last = first + Holidays.daysInMonth(month, year) - 1;
        LunarCalendar.Lunar a = DayInfo.of(first).lunar, b = DayInfo.of(last).lunar;
        String m = a.month == b.month && a.leap == b.leap ? "tháng " + a.month + (a.leap ? " nhuận" : "")
                : "tháng " + a.month + (a.leap ? " nhuận" : "") + " – " + b.month + (b.leap ? " nhuận" : "");
        return "Âm lịch " + m + " · " + DayInfo.yearName(a.year);
    }

    /** Lịch tháng cỡ lớn (widget 4x5, 4x6, trong app, màn hình khóa): số dương, ngày âm, tên ngày lễ. */
    void drawCard(Canvas c, float w, float h, int todayJd, int selJd, Set<Integer> events, Set<Integer> device,
                  java.util.Map<Integer, String> names, Set<Integer> offDays, boolean onDark) {
        Pal pal = new Pal(onDark);
        float pad = w * 0.03f, rad = Math.min(w, h) * 0.05f;
        glass(c, w, h, rad, onDark);
        float th = titleH(h, false), hh = headH(h, false);
        float iw = w - 2 * pad;
        title(c, pad + iw * 0.01f, pad + th * 0.7f, iw * 0.98f, Math.min(th * 0.62f, w * 0.05f), "Tháng " + month + "/" + year, lunarMonthsText(), pal);
        float cw = iw / 7f, top = pad + th;
        header(c, pad, top + hh * 0.72f, cw, Math.min(hh * 0.66f, cw * 0.32f), pal);
        float gy = top + hh, ch = (h - pad - gy) / rows;
        float num = Math.min(ch * 0.4f, cw * 0.4f);
        boolean withNames = names != null && ch > num * 2.4f;
        if (withNames) num = Math.min(ch * 0.34f, cw * 0.38f);
        float lun = num * 0.56f, nameSize = num * 0.36f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        for (int k = 0; k < rows * 7; k++) {
            int jd = firstJd + k, col = k % 7, row = k / 7;
            DayInfo i = DayInfo.of(jd);
            boolean other = i.month != month, today = jd == todayJd;
            float cx = pad + cw * col + cw / 2, y = gy + ch * row;
            float block = num + lun * 1.15f;
            float by = y + (withNames ? ch * 0.08f : (ch - block) / 2);
            if (today) todayBox(c, cx, by + block / 2, Math.min(cw * 0.84f, block * 1.7f), block * 1.32f);
            else if (jd == selJd) {
                Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
                s.setStyle(Paint.Style.STROKE); s.setStrokeWidth(Math.max(2, num * 0.08f)); s.setColor(0xFFC62828);
                float bw = Math.min(cw * 0.84f, block * 1.7f), bh = block * 1.32f, cy = by + block / 2;
                c.drawRoundRect(new RectF(cx - bw / 2, cy - bh / 2, cx + bw / 2, cy + bh / 2), bh * 0.24f, bh * 0.24f, s);
            }
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(num);
            if (today) p.clearShadowLayer(); else pal.shadow(p, num);
            p.setColor(today ? 0xFFFFFFFF : pal.ink);
            p.setAlpha(other ? 85 : 255);
            c.drawText(String.valueOf(i.day), cx, by + num * 0.86f, p);
            boolean first = i.lunar.day == 1;
            p.setTypeface(first ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setTextSize(lun);
            p.setColor(today ? 0xFFFFFFFF : first ? pal.red : pal.lunar);
            p.setAlpha(other ? 85 : 255);
            c.drawText(first ? i.lunar.day + "/" + i.lunar.month : String.valueOf(i.lunar.day), cx, by + num + lun * 0.95f, p);
            if (withNames && !other) {
                String nm = names.get(jd);
                if (nm != null) {
                    p.setTypeface(Typeface.DEFAULT_BOLD);
                    p.setTextSize(nameSize);
                    p.setColor(pal.red);
                    p.setAlpha(255);
                    c.drawText(ellipsize(p, nm, cw - nameSize * 0.4f), cx, Math.min(y + ch - nameSize * 0.35f, by + block + nameSize * 1.9f), p);
                }
            }
        }
    }

    /** Lịch tháng thu nhỏ cho thẻ 4x2: thứ có màu, số dương to, ngày âm nhỏ cạnh số, hôm nay ô đỏ. */
    void drawMini(Canvas c, float w, float h, int todayJd, Set<Integer> events, Set<Integer> offDays, boolean onDark) {
        Pal pal = new Pal(onDark);
        float pad = Math.min(w, h) * 0.045f, rad = Math.min(w, h) * 0.08f;
        glass(c, w, h, rad, onDark);
        float hh = h * 0.13f, iw = w - 2 * pad, cw = iw / 7f, top = pad * 0.8f;
        header(c, pad, top + hh * 0.74f, cw, Math.min(hh * 0.7f, cw * 0.38f), pal);
        float gy = top + hh, ch = (h - pad * 0.7f - gy) / rows;
        float num = Math.min(ch * 0.74f, cw * 0.46f), lun = num * 0.55f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.LEFT);
        for (int k = 0; k < rows * 7; k++) {
            int jd = firstJd + k, col = k % 7, row = k / 7;
            DayInfo i = DayInfo.of(jd);
            if (i.month != month) continue; // ngày tháng khác để trống cho gọn
            boolean today = jd == todayJd, first = i.lunar.day == 1;
            String ds = String.valueOf(i.day), ls = first ? i.lunar.day + "/" + i.lunar.month : String.valueOf(i.lunar.day);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(num);
            float dw = p.measureText(ds);
            p.setTypeface(first ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setTextSize(lun);
            float lw = p.measureText(ls), gap = num * 0.06f, total = dw + gap + lw;
            float cx = pad + cw * col + cw / 2, cy = gy + ch * row + ch / 2, x = cx - total / 2, base = cy + num * 0.36f;
            if (today) todayBox(c, cx, cy, Math.min(cw * 0.98f, total + num * 0.5f), Math.min(ch * 0.98f, num * 1.35f));
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(num);
            if (today) p.clearShadowLayer(); else pal.shadow(p, num);
            p.setColor(today ? 0xFFFFFFFF : pal.ink);
            c.drawText(ds, x, base, p);
            p.setTypeface(first ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setTextSize(lun);
            p.setColor(today ? 0xFFFFFFFF : first ? pal.red : pal.lunar);
            c.drawText(ls, x + dw + gap, base, p);
        }
    }

    static String ellipsize(Paint p, String s, float max) {
        if (p.measureText(s) <= max) return s;
        while (s.length() > 1 && p.measureText(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s.trim() + "…";
    }

    int hitCard(float x, float y, float w, float h) {
        float pad = w * 0.03f, iw = w - 2 * pad, cw = iw / 7f;
        float gy = pad + titleH(h, false) + headH(h, false), ch = (h - pad - gy) / rows;
        if (y < gy || x < pad || x >= w - pad) return -1;
        int col = (int) ((x - pad) / cw), row = (int) ((y - gy) / ch);
        if (row < 0 || row >= rows || col < 0 || col > 6) return -1;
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
