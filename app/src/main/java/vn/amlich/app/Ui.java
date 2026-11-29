package vn.amlich.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Bộ công cụ dựng giao diện bằng code (không cần thư viện ngoài). */
final class Ui {
    static final int PAPER = 0xFFFFF9EE, PAPER2 = 0xFFFFF4E0, INK = 0xFF2B2118, MUTED = 0xFF8A7A66, SUB = 0xFF6B5A48,
            RED = 0xFFC62828, RED_SOFT = 0xFFF3C2BB, LINE = 0xFFE8DCC6, SOFT = 0xFFFFF1DA, GOOD_BG = 0xFFDDF1E7, GOOD = 0xFF17603F,
            BAD_BG = 0xFFF8DEDA, BAD = 0xFF9B2A20, NEU_BG = 0xFFEFE5D2, JADE = 0xFF1F7A5C, GOLD = 0xFFB8862B, BLUE = 0xFF2F6FB5,
            NIGHT = 0xFF0E1424, MOONLIGHT = 0xFFF7EBC0, BORDER = 0xFFE1D3BB;
    static final int[] RATE_COLORS = {0xFF9B2A20, 0xFFB4541C, 0xFF8A6D1A, 0xFF1F7A5C, 0xFF17603F};

    final Context c;
    final float density;
    Typeface serif = Typeface.create("serif", Typeface.BOLD);
    Typeface serifItalic = Typeface.create("serif", Typeface.ITALIC);

    Ui(Context c) { this.c = c; this.density = c.getResources().getDisplayMetrics().density; }

    int dp(float v) { return Math.round(v * density); }

    static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(radiusPx);
        return g;
    }

    GradientDrawable roundStroke(int color, int stroke, float radiusDp) {
        GradientDrawable g = round(color, dp(radiusDp));
        g.setStroke(dp(1), stroke);
        return g;
    }

    TextView tv(CharSequence text, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(text); t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); t.setTextColor(color);
        return t;
    }

    TextView bold(CharSequence text, float sp, int color) {
        TextView t = tv(text, sp, color); t.setTypeface(Typeface.DEFAULT_BOLD); return t;
    }

    TextView label(String text) {
        TextView t = bold(text.toUpperCase(), 12, MUTED);
        t.setLetterSpacing(0.08f);
        t.setPadding(0, 0, 0, dp(4));
        return t;
    }

    LinearLayout v() { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }

    LinearLayout h() {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }

    /** Khối nội dung có đường kẻ phía trên. */
    LinearLayout box(String title) {
        LinearLayout l = v();
        l.setPadding(0, dp(10), 0, dp(10));
        View line = new View(c);
        line.setBackgroundColor(LINE);
        l.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        if (title != null) {
            TextView t = label(title);
            t.setPadding(0, dp(10), 0, dp(4));
            l.addView(t);
        }
        return l;
    }

    TextView chip(String text, int bg, int fg) {
        TextView t = bold(text, 12, fg);
        t.setBackground(round(bg, dp(20)));
        t.setPadding(dp(9), dp(3), dp(9), dp(3));
        return t;
    }

    Button button(String text, boolean primary) {
        Button b = new Button(c);
        b.setText(text); b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(primary ? Color.WHITE : INK);
        b.setBackground(round(primary ? RED : NEU_BG, dp(12)));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setMinHeight(dp(40)); b.setMinimumHeight(dp(40));
        b.setStateListAnimator(null);
        return b;
    }

    /** Hàng danh sách: tên + dòng phụ bên trái, giá trị bên phải. */
    LinearLayout row(CharSequence title, CharSequence sub, CharSequence right, int rightColor) {
        LinearLayout r = h();
        r.setPadding(0, dp(7), 0, dp(7));
        LinearLayout left = v();
        left.addView(tv(title, 14, INK));
        if (sub != null && sub.length() > 0) left.addView(tv(sub, 12, MUTED));
        r.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (right != null) {
            TextView rt = bold(right, 14, rightColor);
            rt.setPadding(dp(8), 0, 0, 0);
            r.addView(rt);
        }
        return r;
    }

    static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    LinearLayout.LayoutParams marginTop(int dpTop) {
        LinearLayout.LayoutParams p = match(); p.topMargin = dp(dpTop); return p;
    }

    /** Bố cục tự xuống dòng cho các chip. */
    static final class Flow extends ViewGroup {
        final int gap;
        Flow(Context c, int gapPx) { super(c); this.gap = gapPx; }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int maxW = MeasureSpec.getSize(wSpec) - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, lineH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View ch = getChildAt(i);
                if (ch.getVisibility() == GONE) continue;
                ch.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
                if (x > 0 && x + ch.getMeasuredWidth() > maxW) { x = 0; y += lineH + gap; lineH = 0; }
                x += ch.getMeasuredWidth() + gap;
                lineH = Math.max(lineH, ch.getMeasuredHeight());
            }
            setMeasuredDimension(MeasureSpec.getSize(wSpec), y + lineH + getPaddingTop() + getPaddingBottom());
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int maxW = r - l - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, lineH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View ch = getChildAt(i);
                if (ch.getVisibility() == GONE) continue;
                int w = ch.getMeasuredWidth(), h = ch.getMeasuredHeight();
                if (x > 0 && x + w > maxW) { x = 0; y += lineH + gap; lineH = 0; }
                ch.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + w, getPaddingTop() + y + h);
                x += w + gap;
                lineH = Math.max(lineH, h);
            }
        }
    }

    Flow flow() { return new Flow(c, dp(6)); }
}
