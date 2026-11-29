package vn.amlich.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Icon;

import java.util.ArrayList;
import java.util.List;

/** Lối tắt chức năng: gửi ra màn hình chờ và menu khi giữ biểu tượng app. */
final class Shortcuts {
    static final String EXTRA_DO = "do";
    // id, tên, tab, tool, việc cần làm, biểu tượng, màu
    static final Object[][] ITEMS = {
            {"today", "Hôm nay", MainActivity.TAB_TODAY, null, null, "📅", 0xFFC62828},
            {"count", "Đếm ngược", MainActivity.TAB_HOLI, null, null, "⏳", 0xFFB71C1C},
            {"moon", "Tuần trăng", MainActivity.TAB_TOOLS, "moon", null, "🌙", 0xFF1E2A44},
            {"conv", "Đổi ngày âm dương", MainActivity.TAB_TOOLS, "conv", null, "🔄", 0xFF1F7A5C},
            {"add", "Thêm sự kiện", MainActivity.TAB_HOLI, null, "add", "➕", 0xFFB8862B},
            {"age", "Ngày tốt theo tuổi", MainActivity.TAB_TOOLS, "age", null, "☯️", 0xFF6B4E9B},
            {"cal", "Lịch tháng", MainActivity.TAB_CAL, null, null, "🗓️", 0xFF2F6FB5},
    };

    static Intent intent(Context c, Object[] it) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setClass(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra(MainActivity.EXTRA_TAB, (Integer) it[2]);
        if (it[3] != null) i.putExtra(MainActivity.EXTRA_TOOL, (String) it[3]);
        if (it[4] != null) i.putExtra(EXTRA_DO, (String) it[4]);
        return i;
    }

    static Bitmap iconBitmap(Context c, Object[] it) {
        int s = Math.round(96 * c.getResources().getDisplayMetrics().density);
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor((Integer) it[6]);
        cv.drawRoundRect(new RectF(0, 0, s, s), s * 0.28f, s * 0.28f, p);
        if ("moon".equals(it[0])) {
            MoonDrawer.draw(cv, s / 2f, s / 2f, s * 0.32f, DayInfo.of(DayInfo.todayJd()).moon().angle, false);
        } else {
            p.setTextSize(s * 0.5f);
            p.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = p.getFontMetrics();
            cv.drawText((String) it[5], s / 2f, s / 2f - (fm.ascent + fm.descent) / 2, p);
        }
        return b;
    }

    static ShortcutInfo info(Context c, Object[] it) {
        return new ShortcutInfo.Builder(c, (String) it[0])
                .setShortLabel((String) it[1])
                .setLongLabel((String) it[1])
                .setIcon(Icon.createWithBitmap(iconBitmap(c, it)))
                .setIntent(intent(c, it))
                .build();
    }

    /** Menu khi giữ lâu biểu tượng app (tối đa 4 mục). */
    static void publishDynamic(Context c) {
        ShortcutManager sm = c.getSystemService(ShortcutManager.class);
        if (sm == null) return;
        List<ShortcutInfo> l = new ArrayList<>();
        int max = Math.min(4, sm.getMaxShortcutCountPerActivity());
        for (int k = 0; k < ITEMS.length && l.size() < max; k++) {
            if ("today".equals(ITEMS[k][0]) || "cal".equals(ITEMS[k][0]) || "age".equals(ITEMS[k][0])) continue;
            l.add(info(c, ITEMS[k]));
        }
        try { sm.setDynamicShortcuts(l); } catch (Exception ignored) {}
    }

    /** Gửi một chức năng ra màn hình chờ. Trả về false nếu màn hình chính không hỗ trợ. */
    static boolean pin(Context c, Object[] it) {
        ShortcutManager sm = c.getSystemService(ShortcutManager.class);
        if (sm == null || !sm.isRequestPinShortcutSupported()) return false;
        try { return sm.requestPinShortcut(info(c, it), null); } catch (Exception e) { return false; }
    }
}
