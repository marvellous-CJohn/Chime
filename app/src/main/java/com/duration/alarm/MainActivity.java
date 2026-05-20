package com.duration.alarm;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends android.app.Activity {
    private LinearLayout listBox;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        requestNotificationPermission();
        buildLayout();
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAlarms();
    }

    private void buildLayout() {
        FrameLayout shell = new FrameLayout(this);
        shell.setBackgroundColor(Ui.BG);

        LinearLayout root = Ui.root(this);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 26), Ui.dp(this, 18), Ui.dp(this, 18));
        shell.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        TextView title = text("Chime", 38, Ui.TEXT, Typeface.BOLD);
        root.addView(title);

        TextView hint = text(QuoteLibrary.random(), 15, Ui.MUTED, Typeface.NORMAL);
        hint.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 16));
        root.addView(hint);

        ScrollView scrollView = new ScrollView(this);
        listBox = Ui.root(this);
        listBox.setBackgroundColor(Color.TRANSPARENT);
        emptyView = text("还没有闹钟\n点击右下角 + 添加", 18, Ui.MUTED, Typeface.BOLD);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(0, Ui.dp(this, 80), 0, Ui.dp(this, 80));
        listBox.addView(emptyView);
        scrollView.addView(listBox);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1
        ));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setBackgroundColor(Color.TRANSPARENT);

        Button add = floatingButton("+", 32, Ui.SAGE, Ui.INK);
        add.setOnClickListener(v -> startActivity(new Intent(this, AddAlarmActivity.class)));
        actions.addView(add, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60)));

        ImageButton voice = floatingIconButton(R.drawable.ic_mic, Ui.BLUE);
        voice.setOnClickListener(v -> startActivity(new Intent(this, VoiceAlarmActivity.class)));
        voice.setOnLongClickListener(v -> {
            Intent intent = new Intent(this, VoiceAlarmActivity.class);
            intent.putExtra("autoListen", true);
            startActivity(intent);
            return true;
        });
        LinearLayout.LayoutParams voiceParams = new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60));
        voiceParams.leftMargin = Ui.dp(this, 12);
        actions.addView(voice, voiceParams);

        FrameLayout.LayoutParams actionParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        actionParams.gravity = Gravity.RIGHT | Gravity.BOTTOM;
        actionParams.rightMargin = Ui.dp(this, 18);
        actionParams.bottomMargin = Ui.dp(this, 24);
        shell.addView(actions, actionParams);

        setContentView(shell);
    }

    private Button floatingButton(String label, int textSize, int color, int textColor) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(textSize);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(textColor);
        button.setBackground(Ui.rounded(this, color, 999, Color.argb(40, 255, 255, 255)));
        return button;
    }

    private ImageButton floatingIconButton(int iconRes, int color) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(iconRes);
        button.setColorFilter(Ui.INK);
        button.setBackground(Ui.rounded(this, color, 999, Color.argb(40, 255, 255, 255)));
        button.setScaleType(ImageButton.ScaleType.CENTER);
        button.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        return button;
    }

    private void renderAlarms() {
        listBox.removeAllViews();
        List<AlarmItem> items = AlarmStore.load(this);
        if (items.isEmpty()) {
            listBox.addView(emptyView);
            return;
        }
        for (AlarmItem item : items) {
            listBox.addView(swipeAlarmRow(item), marginBottom(Ui.dp(this, 12)));
        }
    }

    private void requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 3001);
        }
    }

    private FrameLayout swipeAlarmRow(AlarmItem item) {
        FrameLayout container = new FrameLayout(this);
        container.setClipChildren(true);
        container.setClipToPadding(true);

        Button delete = new Button(this);
        delete.setText("×");
        delete.setTextSize(28);
        delete.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        delete.setTextColor(Color.WHITE);
        delete.setBackground(Ui.rounded(this, Color.rgb(190, 76, 70), 999, Color.argb(35, 255, 255, 255)));
        delete.setAlpha(0f);
        delete.setEnabled(false);
        delete.setClickable(false);
        delete.setOnClickListener(v -> deleteAlarm(item.id));
        FrameLayout.LayoutParams deleteParams = new FrameLayout.LayoutParams(Ui.dp(this, 58), Ui.dp(this, 58));
        deleteParams.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        deleteParams.rightMargin = Ui.dp(this, 8);
        container.addView(delete, deleteParams);

        LinearLayout row = alarmRow(item);
        container.addView(row, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        ));
        attachSwipe(row, delete);
        return container;
    }

    private LinearLayout alarmRow(AlarmItem item) {
        LinearLayout row = Ui.root(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16));
        applyAlarmStateStyle(row, item.enabled);
        row.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddAlarmActivity.class);
            intent.putExtra("alarmId", item.id);
            startActivity(intent);
        });

        LinearLayout texts = Ui.root(this);
        texts.setBackgroundColor(Color.TRANSPARENT);
        int primaryColor = item.enabled ? Ui.INK : Ui.TEXT;
        int secondaryColor = item.enabled ? Color.rgb(52, 62, 56) : Ui.MUTED;
        String alarmName = item.name == null || item.name.trim().isEmpty() ? "未命名闹钟" : item.name.trim();
        TextView name = text(alarmName, 20, primaryColor, Typeface.BOLD);
        TextView time = text(formatClock(item.plannedAt), 38, primaryColor, Typeface.BOLD);
        TextView detail = text(formatDuration(item.durationSeconds) + " 后响铃 · " + AlarmSound.NAMES[item.soundIndex], 14, secondaryColor, Typeface.BOLD);
        texts.addView(name);
        texts.addView(time);
        texts.addView(detail);

        Switch toggle = new Switch(this);
        toggle.setChecked(item.enabled);
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> handleToggle(buttonView, item.id, isChecked));

        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(toggle);
        return row;
    }

    private void attachSwipe(View row, View delete) {
        final float[] downX = new float[1];
        final float[] startTranslation = new float[1];
        final boolean[] moved = new boolean[1];
        int reveal = Ui.dp(this, 74);
        row.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX[0] = event.getRawX();
                    startTranslation[0] = view.getTranslationX();
                    moved[0] = false;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - downX[0];
                    if (Math.abs(dx) > Ui.dp(this, 8)) moved[0] = true;
                    float next = easedSwipeTranslation(startTranslation[0] + dx, reveal);
                    view.setTranslationX(next);
                    delete.setAlpha(Math.min(1f, Math.abs(next) / reveal));
                    boolean fullyOpen = Math.abs(next) >= reveal * 0.96f;
                    delete.setEnabled(fullyOpen);
                    delete.setClickable(fullyOpen);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float target = view.getTranslationX() < -reveal / 2f ? -reveal : 0;
                    view.animate().translationX(target).setDuration(160).start();
                    delete.animate().alpha(target < 0 ? 1f : 0f).setDuration(160).start();
                    boolean open = target < 0;
                    delete.setEnabled(open);
                    delete.setClickable(open);
                    return moved[0];
                default:
                    return false;
            }
        });
    }

    private float easedSwipeTranslation(float rawTranslation, int reveal) {
        float linearOpen = Math.max(0, Math.min(reveal, -rawTranslation));
        float progress = linearOpen / reveal;
        float eased = (float) Math.pow(progress, 1.65f);
        return -reveal * eased;
    }

    private void deleteAlarm(int alarmId) {
        AlarmScheduler.cancel(this, alarmId);
        AlarmStore.delete(this, alarmId);
        AlarmKeepAliveService.stopIfNoEnabledAlarms(this);
        Toast.makeText(this, "闹钟已删除", Toast.LENGTH_SHORT).show();
        renderAlarms();
    }

    private void handleToggle(CompoundButton buttonView, int alarmId, boolean isChecked) {
        if (isChecked && !AlarmScheduler.canSchedule(this)) {
            buttonView.setChecked(false);
            Toast.makeText(this, "请允许精确闹钟权限", Toast.LENGTH_LONG).show();
            startActivity(AlarmScheduler.permissionIntent());
            return;
        }
        AlarmStore.setEnabled(this, alarmId, isChecked);
        if (isChecked) {
            AlarmItem refreshed = AlarmStore.find(this, alarmId);
            if (refreshed != null) {
                AlarmScheduler.schedule(this, refreshed);
                AlarmKeepAliveService.start(this);
            }
        } else {
            AlarmScheduler.cancel(this, alarmId);
            AlarmKeepAliveService.stopIfNoEnabledAlarms(this);
        }
        renderAlarms();
    }

    private void applyAlarmStateStyle(LinearLayout row, boolean enabled) {
        if (enabled) {
            row.setBackground(Ui.rounded(this, Color.rgb(174, 190, 176), 22, Color.argb(80, 255, 255, 255)));
        } else {
            row.setBackground(Ui.panel(this));
        }
    }

    private LinearLayout.LayoutParams marginBottom(int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = bottom;
        return params;
    }

    private TextView text(String value, int sp, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        view.setTypeface(Typeface.DEFAULT, style);
        return view;
    }

    private String formatClock(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(millis));
    }

    private String formatDuration(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) return String.format(Locale.CHINA, "%d小时%02d分钟%02d秒", hours, minutes, seconds);
        if (minutes > 0) return String.format(Locale.CHINA, "%d分钟%02d秒", minutes, seconds);
        return String.format(Locale.CHINA, "%d秒", seconds);
    }
}
