package com.example.alarmclock;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.os.Vibrator;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

/** Full-screen ringing screen, shown over the lock screen. */
public class AlarmActivity extends Activity {
    private static final long AUTO_SILENCE_MS = 10 * 60_000L;

    private MediaPlayer player;
    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;
    private final Handler handler = new Handler();
    private int alarmId;
    private TextView labelView;

    private final Runnable autoSilence = new Runnable() {
        @Override public void run() { snooze(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON);

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alarmclock:ring");
        wakeLock.acquire(AUTO_SILENCE_MS + 60_000L);

        buildUi();
        handleIntent(getIntent());
        startRinging();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1);
        boolean snooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false);
        Alarm a = AlarmStore.find(this, alarmId);
        String label = "Alarm";
        if (a != null) {
            if (!a.label.isEmpty()) label = a.label;
            if (!snooze) {
                if (a.isRepeating()) {
                    AlarmScheduler.schedule(this, a);   // queue next occurrence
                } else {
                    a.enabled = false;                   // one-shot alarm is used up
                    AlarmStore.put(this, a);
                }
            }
        }
        labelView.setText(snooze ? label + " (snoozed)" : label);
        handler.removeCallbacks(autoSilence);
        handler.postDelayed(autoSilence, AUTO_SILENCE_MS);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0xFF000000);
        int pad = dp(32);
        root.setPadding(pad, pad, pad, pad);

        TextView time = new TextView(this);
        Calendar c = Calendar.getInstance();
        time.setText(DateFormat.getTimeFormat(this).format(c.getTime()));
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 72);
        time.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        time.setTextColor(Color.WHITE);
        time.setGravity(Gravity.CENTER);
        root.addView(time);

        labelView = new TextView(this);
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        labelView.setTextColor(MainActivity.ACCENT);
        labelView.setGravity(Gravity.CENTER);
        labelView.setPadding(0, dp(8), 0, dp(64));
        root.addView(labelView);

        Button snoozeBtn = makeButton("Snooze " + AlarmScheduler.SNOOZE_MINUTES + " min", 0xFF333333, Color.WHITE);
        snoozeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { snooze(); }
        });
        root.addView(snoozeBtn, buttonParams());

        Button dismissBtn = makeButton("Dismiss", MainActivity.ACCENT, Color.BLACK);
        dismissBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dismiss(); }
        });
        root.addView(dismissBtn, buttonParams());

        setContentView(root);
    }

    private Button makeButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        b.setTextColor(fg);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(40));
        b.setBackground(d);
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(72));
        lp.topMargin = dp(16);
        return lp;
    }

    private void startRinging() {
        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setDataSource(this, uri);
            player.setLooping(true);
            player.prepare();
            if (audio.getStreamVolume(AudioManager.STREAM_ALARM) == 0) {
                audio.setStreamVolume(AudioManager.STREAM_ALARM,
                        audio.getStreamMaxVolume(AudioManager.STREAM_ALARM) / 2, 0);
            }
            player.start();
        } catch (Exception e) {
            player = null;
        }

        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(new long[]{0, 800, 600}, 0,
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        }
    }

    private void stopRinging() {
        handler.removeCallbacks(autoSilence);
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
        if (vibrator != null) vibrator.cancel();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
    }

    private void snooze() {
        AlarmScheduler.snooze(this, alarmId);
        stopRinging();
        finish();
    }

    private void dismiss() {
        AlarmScheduler.cancelSnooze(this, alarmId);
        stopRinging();
        finish();
    }

    @Override
    public void onBackPressed() {
        // Must choose Snooze or Dismiss.
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            snooze();   // volume keys snooze, like most alarm clocks
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        stopRinging();
        super.onDestroy();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
