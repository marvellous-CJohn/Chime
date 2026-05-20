package com.duration.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

public final class AlarmScheduler {
    private AlarmScheduler() {
    }

    public static boolean canSchedule(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return android.os.Build.VERSION.SDK_INT < 31 || manager == null || manager.canScheduleExactAlarms();
    }

    public static Intent permissionIntent() {
        return new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
    }

    public static void schedule(Context context, AlarmItem item) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return;
        PendingIntent pendingIntent = pendingIntent(context, item);
        manager.setAlarmClock(new AlarmManager.AlarmClockInfo(item.plannedAt, pendingIntent), pendingIntent);
    }

    public static void cancel(Context context, int id) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) return;
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        manager.cancel(pendingIntent);
    }

    private static PendingIntent pendingIntent(Context context, AlarmItem item) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("alarmId", item.id);
        intent.putExtra("soundIndex", item.soundIndex);
        intent.putExtra("plannedAt", item.plannedAt);
        return PendingIntent.getBroadcast(
                context, item.id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
