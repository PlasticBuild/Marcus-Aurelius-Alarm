package com.stoicdawn.alarm;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Date;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff171a16;
    private static final int PANEL = 0xff262a23;
    private static final int TEXT = 0xfff9eee0;
    private static final int MUTED = 0xffd0c6b4;
    private static final int ACCENT = 0xffe3bd83;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences state;
    private TextView time;
    private TextView status;
    private Button save;
    private Button dismiss;
    private Switch daily;
    private Button readingStyle;
    private TextView excerpt;
    private TextView credit;
    private AlertDialog readingChooser;
    private int hour;
    private int minute;
    private boolean edited;
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            update();
            handler.postDelayed(this, 500);
        }
    };

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        setVolumeControlStream(AudioManager.STREAM_ALARM);
        state = AlarmReceiver.prefs(this);
        RingService.createChannel(this);
        hour = saved == null ? state.getInt("hour", 7) : saved.getInt("hour");
        minute = saved == null ? state.getInt("minute", 0) : saved.getInt("minute");
        edited = saved != null && saved.getBoolean("edited");
        buildUi(saved == null ? state.getBoolean("daily", true) : saved.getBoolean("daily"));
        boolean firstLaunch = !ReadingStyle.hasSelection(state);
        if (firstLaunch || (saved != null && saved.getBoolean("reading_chooser_open"))) {
            int choice = saved == null ? ReadingStyle.selected(state).ordinal()
                    : saved.getInt("reading_choice", ReadingStyle.selected(state).ordinal());
            showReadingChooser(firstLaunch, choice);
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("hour", hour);
        out.putInt("minute", minute);
        out.putBoolean("edited", edited);
        out.putBoolean("daily", daily.isChecked());
        if (readingChooser != null && readingChooser.isShowing()) {
            out.putBoolean("reading_chooser_open", true);
            out.putInt("reading_choice", readingChooser.getListView().getCheckedItemPosition());
        }
    }

    @Override protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    private void buildUi(boolean repeats) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        LinearLayout frame = new LinearLayout(this);
        frame.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        frame.setPadding(dp(24), dp(26), dp(24), dp(28));
        scroll.addView(frame);

        LinearLayout column = new LinearLayout(this) {
            @Override protected void onMeasure(int width, int height) {
                super.onMeasure(MeasureSpec.makeMeasureSpec(
                        Math.min(dp(540), MeasureSpec.getSize(width)), MeasureSpec.EXACTLY), height);
            }
        };
        column.setOrientation(LinearLayout.VERTICAL);
        frame.addView(column, new LinearLayout.LayoutParams(-1, -2));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_dawn);
        LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(48), dp(48));
        iconSize.gravity = Gravity.CENTER_HORIZONTAL;
        column.addView(icon, iconSize);
        TextView title = label("Stoic Dawn", 42, TEXT);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        add(column, title, 5);
        TextView subtitle = label("Wake up to Marcus Aurelius", 16, MUTED);
        subtitle.setGravity(Gravity.CENTER);
        add(column, subtitle, 4);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(13), dp(20), dp(18));
        panel.setBackground(background(PANEL, 23));
        add(column, panel, 24);
        time = label("", 48, ACCENT);
        time.setGravity(Gravity.CENTER);
        time.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        time.setPadding(0, dp(8), 0, dp(6));
        time.setOnClickListener(view -> new TimePickerDialog(this, (picker, h, m) -> {
            hour = h;
            minute = m;
            edited = true;
            update();
        }, hour, minute, DateFormat.is24HourFormat(this)).show());
        time.setFocusable(true);
        add(panel, time, 0);
        TextView change = label("Tap to change time", 14, MUTED);
        change.setGravity(Gravity.CENTER);
        change.setOnClickListener(view -> time.performClick());
        add(panel, change, 0);

        daily = new Switch(this);
        daily.setText("Repeat daily");
        daily.setTextColor(TEXT);
        daily.setTextSize(16);
        daily.setMinHeight(dp(48));
        daily.setChecked(repeats);
        daily.setOnCheckedChangeListener((button, checked) -> {
            edited = true;
            update();
        });
        add(panel, daily, 10);
        save = button("", ACCENT, BACKGROUND);
        save.setOnClickListener(view -> saveAlarm());
        add(panel, save, 4);
        status = label("", 14, MUTED);
        status.setGravity(Gravity.CENTER);
        add(panel, status, 12);

        dismiss = button("Dismiss ringing alarm", ACCENT, BACKGROUND);
        dismiss.setOnClickListener(view -> stopService(new Intent(this, RingService.class)));
        add(column, dismiss, 12);
        Button test = button("Test alarm in 10 seconds", PANEL, TEXT);
        test.setOnClickListener(view -> {
            if (!checkPermissions()) return;
            AlarmReceiver.test(this);
            Toast.makeText(this, "Test scheduled. You can lock the screen now.", Toast.LENGTH_LONG).show();
        });
        add(column, test, 12);

        readingStyle = button("", PANEL, TEXT);
        readingStyle.setOnClickListener(view -> showReadingChooser(false, ReadingStyle.selected(state).ordinal()));
        add(column, readingStyle, 12);

        excerpt = label("", 19, TEXT);
        excerpt.setTypeface(Typeface.create("serif", Typeface.ITALIC));
        excerpt.setGravity(Gravity.CENTER);
        add(column, excerpt, 24);
        credit = label("", 13, MUTED);
        credit.setGravity(Gravity.CENTER);
        add(column, credit, 7);
        setContentView(scroll);
        updateReading();
        update();
    }

    private void showReadingChooser(boolean firstLaunch, int initialChoice) {
        ReadingStyle[] styles = ReadingStyle.values();
        CharSequence[] labels = new CharSequence[styles.length];
        for (int index = 0; index < styles.length; index++) {
            labels[index] = styles[index].label;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Choose what your alarm reads")
                .setSingleChoiceItems(labels, initialChoice, (dialog, index) -> {})
                .setPositiveButton(firstLaunch ? "Continue" : "Save", (dialog, which) -> {
                    int selected = ((AlertDialog) dialog).getListView().getCheckedItemPosition();
                    styles[selected].save(state);
                    updateReading();
                });
        if (firstLaunch) {
            builder.setCancelable(false);
        } else {
            builder.setNegativeButton("Cancel", null);
        }
        readingChooser = builder.show();
    }

    private void updateReading() {
        ReadingStyle style = ReadingStyle.selected(state);
        readingStyle.setText(style.label);
        readingStyle.setContentDescription("Change reading style. Current selection: " + style.label);
        Quote sample = Quote.all(this, style).get(0);
        excerpt.setText("“" + sample.words + "”");
        credit.setText(sample.credit());
    }

    private void saveAlarm() {
        boolean active = state.getBoolean("enabled", false);
        if (active && !edited) {
            AlarmReceiver.cancel(this);
            state.edit().putBoolean("enabled", false).commit();
        } else {
            if (!checkPermissions()) return;
            AlarmReceiver.schedule(this, hour, minute);
            state.edit().putInt("hour", hour).putInt("minute", minute)
                    .putBoolean("daily", daily.isChecked()).putBoolean("enabled", true).commit();
            edited = false;
        }
        update();
    }

    private boolean checkPermissions() {
        if (Build.VERSION.SDK_INT >= 31 && !AlarmReceiver.manager(this).canScheduleExactAlarms()) {
            new AlertDialog.Builder(this).setTitle("Allow alarms")
                    .setMessage("Enable Alarms & reminders for Stoic Dawn, then return and try again.")
                    .setPositiveButton("Open settings", (dialog, which) -> startActivity(
                            new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:" + getPackageName()))))
                    .setNegativeButton("Cancel", null).show();
            return false;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !state.getBoolean("asked_for_notifications", false)) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            return false;
        }
        return true;
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(code, permissions, grants);
        if (code == 1) {
            state.edit().putBoolean("asked_for_notifications", true).apply();
            Toast.makeText(this, "Tap the alarm button again to schedule it.", Toast.LENGTH_SHORT).show();
        }
    }

    private void update() {
        boolean active = state.getBoolean("enabled", false);
        long selected = AlarmReceiver.nextTime(hour, minute);
        String displayTime = DateFormat.getTimeFormat(this).format(new Date(selected));
        time.setText(displayTime);
        time.setContentDescription(displayTime + ", change alarm time");
        save.setText(active ? (edited ? "Save changes" : "Turn alarm off") : "Set alarm");
        dismiss.setVisibility(RingService.ringing ? View.VISIBLE : View.GONE);
        if (Build.VERSION.SDK_INT >= 31 && !AlarmReceiver.manager(this).canScheduleExactAlarms()) {
            status.setText("Alarm access is required");
        } else if (active) {
            Date next = new Date(AlarmReceiver.nextTime(state.getInt("hour", 7), state.getInt("minute", 0)));
            status.setText("Next alarm  •  " + DateFormat.format("EEE, MMM d", next)
                    + " at " + DateFormat.getTimeFormat(this).format(next));
        } else {
            status.setText("Alarm off");
        }
        if (!getSystemService(NotificationManager.class).areNotificationsEnabled()) {
            status.append("\nAllow notifications for the lock-screen Dismiss button.");
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView label(String words, int size, int color) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String words, int fill, int color) {
        Button view = new Button(this);
        view.setText(words);
        view.setTextColor(color);
        view.setTextSize(16);
        view.setAllCaps(false);
        view.setMinHeight(dp(52));
        view.setBackground(new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x404c4c4c), background(fill, 14), null));
        return view;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        layout.topMargin = dp(top);
        parent.addView(child, layout);
    }
}
