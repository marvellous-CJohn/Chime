package com.duration.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.os.IBinder;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlarmRingingService extends Service {
    private static final String CHANNEL_ID = "chime_ringing_alarm";
    private static final int NOTIFICATION_ID = 3001;
    private final SoundPlayer soundPlayer = new SoundPlayer();
    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;

    public static void start(Context context, int alarmId, int soundIndex, long plannedAt) {
        Intent intent = new Intent(context, AlarmRingingService.class);
        intent.putExtra("alarmId", alarmId);
        intent.putExtra("soundIndex", soundIndex);
        intent.putExtra("plannedAt", plannedAt);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void stop(Context context) {
        context.stopService(new Intent(context, AlarmRingingService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int alarmId = intent == null ? -1 : intent.getIntExtra("alarmId", -1);
        int soundIndex = intent == null ? 0 : intent.getIntExtra("soundIndex", 0);
        long plannedAt = intent == null ? System.currentTimeMillis() : intent.getLongExtra("plannedAt", System.currentTimeMillis());

        Notification notification = notification(alarmId, soundIndex, plannedAt);
        startForeground(NOTIFICATION_ID, notification);
        acquireWakeLock();
        soundPlayer.loop(soundIndex);
        startVibration();
        showAlarmScreen(alarmId, soundIndex, plannedAt);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        soundPlayer.stop();
        if (vibrator != null) vibrator.cancel();
        releaseWakeLock();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification notification(int alarmId, int soundIndex, long plannedAt) {
        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                this,
                alarmId <= 0 ? 3001 : alarmId,
                alarmIntent(alarmId, soundIndex, plannedAt),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent stopPendingIntent = PendingIntent.getBroadcast(
                this,
                3002,
                new Intent(this, AlarmStopReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String time = new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(plannedAt));
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Chime 闹钟响了")
                .setContentText(time)
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(Notification.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setContentIntent(fullScreenPendingIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止", stopPendingIntent)
                .setOngoing(true)
                .build();
    }

    private Intent alarmIntent(int alarmId, int soundIndex, long plannedAt) {
        Intent intent = new Intent(this, AlarmActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("alarmId", alarmId);
        intent.putExtra("soundIndex", soundIndex);
        intent.putExtra("plannedAt", plannedAt);
        return intent;
    }

    private void showAlarmScreen(int alarmId, int soundIndex, long plannedAt) {
        try {
            startActivity(alarmIntent(alarmId, soundIndex, plannedAt));
        } catch (RuntimeException ignored) {
        }
    }

    private void startVibration() {
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator == null) return;
        long[] pattern = {0, 600, 180, 600, 180, 900};
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
    }

    private void createChannel() {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Chime 响铃",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Chime 到点响铃通知");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    private void acquireWakeLock() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
            if (powerManager == null) return;
            wakeLock = powerManager.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                            | PowerManager.ACQUIRE_CAUSES_WAKEUP
                            | PowerManager.ON_AFTER_RELEASE,
                    "Chime:AlarmWakeLock"
            );
            wakeLock.acquire(10 * 60 * 1000L);
        } catch (RuntimeException ignored) {
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (RuntimeException ignored) {
        } finally {
            wakeLock = null;
        }
    }
}
