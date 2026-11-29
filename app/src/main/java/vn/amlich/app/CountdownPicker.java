package vn.amlich.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Hộp chọn ngày để đếm ngược (dùng trong app và màn hình tùy chỉnh widget). */
final class CountdownPicker {
    interface Cb { void on(Countdown c); }

    static void show(Activity a, Cb cb) {
        int today = DayInfo.todayJd();
        final List<Countdown> opts = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        opts.add(null); labels.add("📅  Chọn ngày bất kỳ…");
        add(opts, labels, Countdown.tet(), today, "🧧  ");
        add(opts, labels, Countdown.cung(), today, "🌕  ");
        for (Holidays.Event e : Prefs.mine(a)) add(opts, labels, Countdown.of(e), today, "★  ");
        for (Holidays.Occurrence o : Holidays.upcoming(today, Holidays.BUILT_IN, 60)) {
            if (o.event == Holidays.TET) continue;
            add(opts, labels, Countdown.of(o.event), today, "");
        }
        new AlertDialog.Builder(a).setTitle("Đếm ngược đến ngày nào?")
                .setItems(labels.toArray(new String[0]), (d, w) -> {
                    if (opts.get(w) == null) custom(a, cb); else cb.on(opts.get(w));
                })
                .setNegativeButton("Hủy", null).show();
    }

    private static void add(List<Countdown> opts, List<String> labels, Countdown c, int today, String icon) {
        int t = c.targetJd(today);
        opts.add(c);
        labels.add(icon + c.title(today) + "  ·  " + DayInfo.dateText(t).substring(0, 5) + " · " + Holidays.inDays(t - today).toLowerCase());
    }

    /** Ngày tự chọn: dương hoặc âm, một lần hoặc hằng năm. */
    static void custom(Activity a, Cb cb) {
        Ui ui = new Ui(a);
        DayInfo ti = DayInfo.of(DayInfo.todayJd());
        LinearLayout f = ui.v();
        f.setPadding(ui.dp(20), ui.dp(8), ui.dp(20), 0);
        EditText name = new EditText(a);
        name.setHint("Tên (vd: Sinh nhật con, Ngày cưới)");
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        f.addView(name);
        RadioGroup cal = new RadioGroup(a);
        cal.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton rS = new RadioButton(a); rS.setText("Dương lịch"); rS.setId(View.generateViewId());
        RadioButton rL = new RadioButton(a); rL.setText("Âm lịch"); rL.setId(View.generateViewId());
        cal.addView(rS); cal.addView(rL); cal.check(rS.getId());
        f.addView(cal);
        LinearLayout pk = ui.h();
        NumberPicker d = new NumberPicker(a); d.setMinValue(1); d.setMaxValue(31); d.setValue(ti.day);
        NumberPicker m = new NumberPicker(a); m.setMinValue(1); m.setMaxValue(12); m.setValue(ti.month);
        NumberPicker y = new NumberPicker(a); y.setMinValue(ti.year - 1); y.setMaxValue(ti.year + 30); y.setValue(ti.year); y.setWrapSelectorWheel(false);
        pk.addView(TabTools.col(ui, "Ngày", d), Ui.weight(1));
        pk.addView(TabTools.col(ui, "Tháng", m), Ui.weight(1));
        pk.addView(TabTools.col(ui, "Năm", y), Ui.weight(1));
        pk.setGravity(Gravity.CENTER);
        f.addView(pk);
        CheckBox yearly = new CheckBox(a);
        yearly.setText("Lặp lại hằng năm (sinh nhật, ngày giỗ…)");
        f.addView(yearly);
        cal.setOnCheckedChangeListener((g, id) -> {
            boolean lunar = id == rL.getId();
            d.setMaxValue(lunar ? 30 : 31);
            int ly = lunar ? ti.lunar.year : ti.year;
            y.setMinValue(ly - 1); y.setMaxValue(ly + 30); y.setValue(ly);
            if (lunar) { d.setValue(ti.lunar.day); m.setValue(ti.lunar.month); } else { d.setValue(ti.day); m.setValue(ti.month); }
        });
        new AlertDialog.Builder(a).setTitle("Chọn ngày đếm ngược").setView(f)
                .setPositiveButton("Đếm ngược", (dlg, w) -> {
                    Holidays.Event e = new Holidays.Event();
                    String n = name.getText().toString().trim();
                    e.name = n.isEmpty() ? "Ngày đặc biệt" : n;
                    e.day = d.getValue(); e.month = m.getValue(); e.year = y.getValue();
                    e.lunar = cal.getCheckedRadioButtonId() == rL.getId();
                    e.repeat = yearly.isChecked() ? Holidays.REPEAT_YEAR : Holidays.REPEAT_ONCE;
                    e.kind = Holidays.KIND_MINE;
                    if (!e.lunar && e.day > Holidays.daysInMonth(e.month, e.year)) {
                        Toast.makeText(a, "Tháng " + e.month + " không có ngày " + e.day, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    cb.on(Countdown.of(e));
                })
                .setNegativeButton("Hủy", null).show();
    }
}
