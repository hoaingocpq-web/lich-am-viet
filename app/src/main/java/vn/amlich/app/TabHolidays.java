package vn.amlich.app;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

final class TabHolidays {
    static void build(MainActivity a, LinearLayout body) {
        Ui ui = a.ui;
        int today = DayInfo.todayJd();
        body.addView(a.tetCard());

        LinearLayout cung = ui.box("Ngày tế lễ (âm lịch)");
        for (Holidays.Occurrence o : Holidays.upcoming(today, Holidays.CUNG, 2)) {
            DayInfo i = DayInfo.of(o.jd);
            LinearLayout row = ui.row(o.event.name + " tháng " + i.lunar.month,
                    DayInfo.WEEKDAY[i.weekday] + ", " + i.dateText() + " · ngày " + i.canChiDay, Holidays.inDays(o.jd - today), Ui.RED);
            ImageView mi = new ImageView(a);
            mi.setImageBitmap(MoonDrawer.bitmap(ui.dp(20), i.moon().angle, false));
            mi.setPadding(0, 0, ui.dp(10), 0);
            row.addView(mi, 0);
            cung.addView(row);
        }
        cung.addView(ui.tv("Mâm cúng gợi ý: hoa tươi, trái cây, nhang đèn, nước sạch; cúng chay hoặc mặn tùy gia đình.", 12, Ui.MUTED));
        body.addView(cung);

        LinearLayout up = ui.box("Lễ tết sắp tới");
        for (Holidays.Occurrence o : Holidays.upcoming(today, a.allEvents(), 20)) {
            DayInfo i = DayInfo.of(o.jd);
            String sub = DayInfo.WEEKDAY[i.weekday] + ", " + i.dateText() + (o.event.lunar ? " · âm " + i.lunarText() : "") + (o.event.dayOff ? " · nghỉ lễ" : "");
            LinearLayout row = ui.row(o.event.name, sub, Holidays.inDays(o.jd - today), o.event.kind == Holidays.KIND_MINE ? Ui.JADE : Ui.RED);
            if (!o.event.note.isEmpty()) row.setOnClickListener(v -> Toast.makeText(a, o.event.name + ": " + o.event.note, Toast.LENGTH_LONG).show());
            up.addView(row);
        }
        body.addView(up);

        List<DeviceCalendar.Ev> dev = a.deviceEvents(today, today + 30);
        if (!dev.isEmpty()) {
            LinearLayout db = ui.box("Google, Outlook · 30 ngày tới");
            int n = 0;
            for (DeviceCalendar.Ev e : dev) {
                if (n++ >= 15) break;
                DayInfo i = DayInfo.of(e.jd);
                db.addView(ui.row(e.title, e.source + " · " + DayInfo.WEEKDAY[i.weekday] + ", " + i.dateText(), Holidays.inDays(e.jd - today), Ui.BLUE));
            }
            body.addView(db);
        }

        LinearLayout mb = ui.box("Sự kiện của tôi");
        final List<Holidays.Event> mine = a.mine();
        if (mine.isEmpty()) mb.addView(ui.tv("Chưa có sự kiện. Thêm ngày giỗ, sinh nhật, hạn đóng tiền…", 14, Ui.MUTED));
        for (int k = 0; k < mine.size(); k++) {
            Holidays.Event e = mine.get(k);
            int nx = Holidays.next(e, today, 420);
            LinearLayout row = ui.row(e.name, e.describe(), nx < 0 ? "Đã qua" : Holidays.inDays(nx - today), Ui.JADE);
            TextView del = ui.bold("Xóa", 13, Ui.BAD);
            del.setPadding(ui.dp(12), ui.dp(6), 0, ui.dp(6));
            final int idx = k;
            del.setContentDescription("Xóa " + e.name);
            del.setOnClickListener(v -> new AlertDialog.Builder(a).setMessage("Xóa \"" + e.name + "\"?")
                    .setPositiveButton("Xóa", (d, w) -> { mine.remove(idx); Prefs.setMine(a, mine); Widgets.updateAll(a); a.show(MainActivity.TAB_HOLI); })
                    .setNegativeButton("Hủy", null).show());
            row.addView(del);
            mb.addView(row);
        }
        android.widget.Button add = ui.button("+ Thêm sự kiện", true);
        add.setOnClickListener(v -> addDialog(a));
        mb.addView(add, TabToday.wrapTop(ui, 8));
        body.addView(mb);
    }

    static void addDialog(MainActivity a) {
        Ui ui = a.ui;
        LinearLayout f = ui.v();
        f.setPadding(ui.dp(20), ui.dp(8), ui.dp(20), 0);
        EditText name = new EditText(a);
        name.setHint("Tên sự kiện (vd: Sinh nhật mẹ)");
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        f.addView(name);
        RadioGroup cal = new RadioGroup(a);
        cal.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton rS = new RadioButton(a); rS.setText("Dương lịch"); rS.setId(View.generateViewId());
        RadioButton rL = new RadioButton(a); rL.setText("Âm lịch"); rL.setId(View.generateViewId());
        cal.addView(rS); cal.addView(rL); cal.check(rL.getId());
        f.addView(cal);
        LinearLayout pk = ui.h();
        NumberPicker day = new NumberPicker(a); day.setMinValue(1); day.setMaxValue(31); day.setValue(1);
        NumberPicker mon = new NumberPicker(a); mon.setMinValue(1); mon.setMaxValue(12); mon.setValue(1);
        pk.addView(ui.tv("Ngày", 14, Ui.MUTED)); pk.addView(day);
        pk.addView(ui.tv("  Tháng", 14, Ui.MUTED)); pk.addView(mon);
        f.addView(pk);
        Spinner rep = new Spinner(a);
        rep.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, new String[]{"Lặp hằng năm", "Lặp hằng tháng", "Chỉ một lần"}));
        f.addView(rep);
        EditText year = new EditText(a);
        year.setHint("Năm (cho sự kiện một lần)");
        year.setInputType(InputType.TYPE_CLASS_NUMBER);
        year.setText(String.valueOf(DayInfo.of(DayInfo.todayJd()).lunar.year));
        f.addView(year);
        new AlertDialog.Builder(a).setTitle("Thêm sự kiện").setView(f)
                .setPositiveButton("Thêm", (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) { Toast.makeText(a, "Hãy nhập tên sự kiện", Toast.LENGTH_SHORT).show(); return; }
                    Holidays.Event e = new Holidays.Event();
                    e.name = n; e.day = day.getValue(); e.month = mon.getValue();
                    e.lunar = cal.getCheckedRadioButtonId() == rL.getId();
                    e.repeat = rep.getSelectedItemPosition();
                    e.kind = Holidays.KIND_MINE;
                    try { e.year = Integer.parseInt(year.getText().toString().trim()); } catch (NumberFormatException ex) { e.year = DayInfo.of(DayInfo.todayJd()).year; }
                    List<Holidays.Event> l = a.mine();
                    l.add(e);
                    Prefs.setMine(a, l);
                    Widgets.updateAll(a);
                    a.show(MainActivity.TAB_HOLI);
                    Toast.makeText(a, "Đã thêm " + n, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Hủy", null).show();
    }
}
