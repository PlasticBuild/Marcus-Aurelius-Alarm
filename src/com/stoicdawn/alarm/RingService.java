package com.stoicdawn.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import java.util.List;

public final class RingService extends Service {
    static final String EXTRA_TEST = "test_alarm";
    private static final String CHANNEL = "spoken_alarms";
    private static final int NOTIFICATION = 1;
    private static final String STOP = "com.stoicdawn.alarm.STOP";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private boolean playingTest;
    static boolean ringing;

    static void createChannel(android.content.Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Spoken alarms",
                NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null, null);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);
        if (ringing) {
            if (!playingTest || test) return START_NOT_STICKY;
            stopPlayback();
        }
        playingTest = test;

        SharedPreferences state = AlarmReceiver.prefs(this);
        ReadingStyle style = ReadingStyle.selected(state);
        List<Quote> quotes = Quote.all(this, style);
        int index = test ? 0 : Math.floorMod(state.getInt(style.rotationKey(), 0), quotes.size());
        Quote quote = quotes.get(index);
        createChannel(this);
        PendingIntent dismiss = PendingIntent.getService(this, 0,
                new Intent(this, RingService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setContentTitle("Stoic Dawn alarm")
                .setContentText(quote.credit())
                .setStyle(new Notification.BigTextStyle().bigText(quote.words + "\n" + quote.credit()))
                .setSmallIcon(R.drawable.ic_dawn)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(AlarmReceiver.openApp(this))
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Dismiss", dismiss).build())
                .build();
        startForeground(NOTIFICATION, notification);
        ringing = true;

        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
        try {
            player = MediaPlayer.create(this, quote.audio, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE);
            if (player == null) {
                stopSelf();
                return START_NOT_STICKY;
            }
            player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            player.setLooping(true);
            player.setOnErrorListener((ignored, what, extra) -> {
                stopSelf();
                return true;
            });
            player.start();
            if (!test) {
                state.edit().putInt(style.rotationKey(), (index + 1) % quotes.size()).apply();
            }
        } catch (RuntimeException error) {
            stopSelf();
        }
        handler.postDelayed(this::stopSelf, 5 * 60 * 1000L);
        return START_NOT_STICKY;
    }

    private void stopPlayback() {
        handler.removeCallbacksAndMessages(null);
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override public void onDestroy() {
        stopPlayback();
        ringing = false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
