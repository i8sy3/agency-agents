package com.example.alarmclock;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import android.widget.ToggleButton;

import java.util.Calendar;
import java.util.List;

public class MainActivity extends Activity {
    static final int ACCENT = 0xFFFF9800;

    private List<Alarm> alarms;
    private AlarmAdapter adapter;
    private TextView header;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF121212);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        header = new TextView(this);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        header.setTextColor(0xFFBBBBBB);
        header.setPadding(dp(20), dp(16), dp(20), dp(8));
        column.addView(header);

        FrameLayout listHolder = new FrameLayout(this);
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setClipToPadding(false);
        list.setPadding(0, 0, 0, dp(96));
        adapter = new AlarmAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                showEditor(alarms.get(pos));
            }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                confirmDelete(alarms.get(pos));
                return true;
            }
        });
        listHolder.addView(list);

        empty = new TextView(this);
        empty.setText("No alarms yet.\nTap + to add one.");
        empty.setGravity(Gravity.CENTER);
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        empty.setTextColor(0xFF888888);
        listHolder.addView(empty, new FrameLayout.LayoutParams(-1, -1));

        column.addView(listHolder, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(column);

        TextView fab = new TextView(this);
        fab.setText("+");
        fab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
        fab.setTextColor(Color.BLACK);
        fab.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(ACCENT);
        fab.setBackground(circle);
        fab.setElevation(dp(6));
        fab.setContentDescription("Add alarm");
        fab.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showEditor(null); }
        });
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(dp(64), dp(64),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        flp.bottomMargin = dp(24);
        root.addView(fab, flp);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        alarms = AlarmStore.load(this);
        adapter.notifyDataSetChanged();
        empty.setVisibility(alarms.isEmpty() ? View.VISIBLE : View.GONE);
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        AlarmManager.AlarmClockInfo next = am.getNextAlarmClock();
        if (next != null && next.getTriggerTime() > System.currentTimeMillis()) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(next.getTriggerTime());
            String day = DateFormat.format("EEE", c).toString();
            header.setText("Next: " + day + " " + formatTime(c.get(Calendar.HOUR_OF_DAY),
                    c.get(Calendar.MINUTE)) + "  ·  " + AlarmScheduler.untilText(next.getTriggerTime()).replace("Alarm in ", "in "));
        } else {
            header.setText("No upcoming alarms");
        }
    }

    String formatTime(int h, int m) {
        if (DateFormat.is24HourFormat(this)) return String.format("%02d:%02d", h, m);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format("%d:%02d %s", h12, m, h < 12 ? "AM" : "PM");
    }

    private void saveAndSchedule(Alarm a, boolean announce) {
        AlarmStore.put(this, a);
        long when = AlarmScheduler.schedule(this, a);
        if (announce && when > 0) {
            Toast.makeText(this, AlarmScheduler.untilText(when), Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private void confirmDelete(final Alarm a) {
        new AlertDialog.Builder(this)
                .setTitle("Delete alarm?")
                .setMessage(formatTime(a.hour, a.minute) + (a.label.isEmpty() ? "" : " – " + a.label))
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        AlarmScheduler.cancel(MainActivity.this, a.id);
                        AlarmStore.remove(MainActivity.this, a.id);
                        refresh();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditor(final Alarm existing) {
        final boolean isNew = existing == null;
        final Alarm a = isNew ? new Alarm() : existing;
        if (isNew) {
            Calendar now = Calendar.getInstance();
            now.add(Calendar.HOUR_OF_DAY, 1);
            a.hour = now.get(Calendar.HOUR_OF_DAY);
            a.minute = 0;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), 0);

        final TimePicker picker = new TimePicker(this);
        picker.setIs24HourView(DateFormat.is24HourFormat(this));
        picker.setHour(a.hour);
        picker.setMinute(a.minute);
        box.addView(picker);

        TextView repeatLabel = new TextView(this);
        repeatLabel.setText("Repeat");
        repeatLabel.setPadding(dp(4), dp(8), 0, dp(4));
        box.addView(repeatLabel);

        LinearLayout dayRow = new LinearLayout(this);
        final ToggleButton[] toggles = new ToggleButton[7];
        for (int i = 0; i < 7; i++) {
            ToggleButton t = new ToggleButton(this);
            String s = Alarm.DAY_SHORT[i].substring(0, 1);
            t.setTextOn(s);
            t.setTextOff(s);
            t.setChecked(a.hasDay(i));
            t.setMinWidth(0);
            t.setMinimumWidth(0);
            t.setPadding(0, 0, 0, 0);
            toggles[i] = t;
            dayRow.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        box.addView(dayRow);

        final EditText label = new EditText(this);
        label.setHint("Label (optional)");
        label.setSingleLine(true);
        label.setText(a.label);
        box.addView(label);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(isNew ? "New alarm" : "Edit alarm")
                .setView(scroll)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (isNew) a.id = AlarmStore.newId(MainActivity.this);
                        a.hour = picker.getHour();
                        a.minute = picker.getMinute();
                        a.label = label.getText().toString().trim();
                        int days = 0;
                        for (int i = 0; i < 7; i++) if (toggles[i].isChecked()) days |= 1 << i;
                        a.days = days;
                        a.enabled = true;
                        saveAndSchedule(a, true);
                    }
                })
                .setNegativeButton("Cancel", null);
        if (!isNew) {
            b.setNeutralButton("Delete", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { confirmDelete(a); }
            });
        }
        b.show();
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private class AlarmAdapter extends BaseAdapter {
        @Override public int getCount() { return alarms == null ? 0 : alarms.size(); }
        @Override public Object getItem(int p) { return alarms.get(p); }
        @Override public long getItemId(int p) { return alarms.get(p).id; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final Alarm a = alarms.get(position);

            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(20), dp(14), dp(16), dp(14));
            GradientDrawable card = new GradientDrawable();
            card.setColor(0xFF1E1E1E);
            card.setCornerRadius(dp(16));
            row.setBackground(card);
            AdapterViewWrapper wrap = new AdapterViewWrapper(MainActivity.this, row);

            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);

            TextView time = new TextView(MainActivity.this);
            time.setText(formatTime(a.hour, a.minute));
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
            time.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            time.setTextColor(a.enabled ? Color.WHITE : 0xFF777777);
            texts.addView(time);

            TextView sub = new TextView(MainActivity.this);
            sub.setText(a.label.isEmpty() ? a.daysText() : a.label + "  ·  " + a.daysText());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            sub.setTextColor(a.enabled ? ACCENT : 0xFF666666);
            texts.addView(sub);

            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));

            Switch sw = new Switch(MainActivity.this);
            sw.setChecked(a.enabled);
            sw.setFocusable(false);
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                    a.enabled = checked;
                    saveAndSchedule(a, checked);
                }
            });
            row.addView(sw);
            return wrap;
        }
    }

    /** Adds outer margin around a card row inside the ListView. */
    private static class AdapterViewWrapper extends FrameLayout {
        AdapterViewWrapper(Context c, View child) {
            super(c);
            int m = Math.round(6 * c.getResources().getDisplayMetrics().density);
            setPadding(m * 2, m, m * 2, m);
            addView(child);
            setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        }
    }
}
