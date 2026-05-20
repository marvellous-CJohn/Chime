package com.duration.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int alarmId = intent.getIntExtra("alarmId", -1);
        if (alarmId > 0) {
            AlarmStore.setEnabled(context, alarmId, false);
        }
        AlarmKeepAliveService.stopIfNoEnabledAlarms(context);
        int soundIndex = intent.getIntExtra("soundIndex", 0);
        long plannedAt = intent.getLongExtra("plannedAt", System.currentTimeMillis());
        AlarmRingingService.start(context, alarmId, soundIndex, plannedAt);
    }
}
