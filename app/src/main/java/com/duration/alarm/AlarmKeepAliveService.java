package com.duration.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

import java.util.List;

public class AlarmKeepAliveService extends Service {
    private static final String CHANNEL_ID = "chime_alarm_service";
    private static final int NOTIFICATION_ID = 2001;

    public static void start(Context context) {
        try {
            Intent intent = new Intent(context, AlarmKeepAliveService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (RuntimeException ignored) {
            // Exact AlarmManager scheduling is the source of truth; keep-alive is only a reliability aid.
        }
    }

    public static void stopIfNoEnabledAlarms(Context context) {
        for (AlarmItem item : AlarmStore.load(context)) {
            if (item.enabled) return;
        }
        try {
            context.stopService(new Intent(context, AlarmKeepAliveService.class));
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(NOTIFICATION_ID, notification());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, notification());
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification notification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        String text = nextAlarmText();
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Chime 正在守候闹钟")
                .setContentText(text)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    private String nextAlarmText() {
        long next = Long.MAX_VALUE;
        List<AlarmItem> items = AlarmStore.load(this);
        for (AlarmItem item : items) {
            if (item.enabled && item.plannedAt < next) next = item.plannedAt;
        }
        if (next == Long.MAX_VALUE) return "暂无开启的闹钟";
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.CHINA);
        return "下一次响铃 " + format.format(new java.util.Date(next));
    }

    private void createChannel() {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Chime 后台闹钟",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("保持 Chime 在后台守候已开启的闹钟");
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.createNotificationChannel(channel);
    }
}
