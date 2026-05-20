package com.duration.alarm;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlarmActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        );
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }

        long plannedAt = getIntent().getLongExtra("plannedAt", System.currentTimeMillis());

        LinearLayout root = Ui.root(this);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24));

        TextView label = Ui.label(this, "闹钟已响");
        TextView time = Ui.bigTime(this, new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(plannedAt)));
        Button stop = Ui.primaryButton(this, "停止闹钟");
        stop.setOnClickListener(v -> {
            AlarmRingingService.stop(this);
            finish();
        });

        root.addView(label);
        root.addView(time);
        root.addView(stop, Ui.matchWrap(Ui.dp(this, 58)));
        setContentView(root);
    }
}
