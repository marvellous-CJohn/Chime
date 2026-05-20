package com.duration.alarm;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AddAlarmActivity extends android.app.Activity {
    private NumberPicker hoursPicker;
    private NumberPicker minutesPicker;
    private NumberPicker secondsPicker;
    private TextView countdownView;
    private TextView ringAtView;
    private EditText nameInput;
    private int selectedSoundIndex = 0;
    private int editingId = -1;
    private final SoundPlayer soundPlayer = new SoundPlayer();
    private HapticTick hapticTick;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        hapticTick = new HapticTick(this);
        editingId = getIntent().getIntExtra("alarmId", -1);
        buildLayout();
        loadEditingAlarm();
        updatePreview(false);
    }

    @Override
    protected void onDestroy() {
        soundPlayer.stop();
        super.onDestroy();
    }

    private void buildLayout() {
        LinearLayout root = Ui.root(this);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 22), Ui.dp(this, 18), Ui.dp(this, 18));

        LinearLayout top = horizontal();
        top.setGravity(Gravity.CENTER_VERTICAL);
        Button back = Ui.secondaryButton(this, "取消");
        back.setOnClickListener(v -> finish());
        TextView title = text(editingId > 0 ? "编辑闹钟" : "添加闹钟", 24, Ui.TEXT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        Button save = Ui.primaryButton(this, "保存");
        save.setOnClickListener(v -> saveAlarm());
        top.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 82), Ui.dp(this, 46)));
        top.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(save, new LinearLayout.LayoutParams(Ui.dp(this, 82), Ui.dp(this, 46)));
        root.addView(top);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout content = Ui.root(this);
        content.setBackgroundColor(Color.TRANSPARENT);
        content.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 16));

        LinearLayout hero = panelBox(Ui.PANEL_DARK);
        hero.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 18));
        hero.addView(Ui.label(this, "剩余时间"));
        countdownView = text("08:00:00", 50, Ui.TEXT, Typeface.BOLD);
        countdownView.setIncludeFontPadding(false);
        countdownView.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 18));
        hero.addView(countdownView);
        LinearLayout alarmRow = horizontal();
        alarmRow.setGravity(Gravity.CENTER_VERTICAL);
        alarmRow.addView(Ui.label(this, "响铃时间"), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        ringAtView = text("--:--", 24, Ui.TEXT, Typeface.BOLD);
        alarmRow.addView(ringAtView);
        hero.addView(alarmRow);
        content.addView(hero);

        LinearLayout pickers = panelBox(Ui.BLUE);
        pickers.setOrientation(LinearLayout.HORIZONTAL);
        pickers.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16));
        hoursPicker = picker(0, 23, 8);
        minutesPicker = picker(0, 59, 0);
        secondsPicker = picker(0, 59, 0);
        pickers.addView(pickerColumn("小时", hoursPicker), weight());
        pickers.addView(pickerColumn("分钟", minutesPicker), weight());
        pickers.addView(pickerColumn("秒", secondsPicker), weight());
        content.addView(pickers, marginTop(Ui.dp(this, 14)));

        LinearLayout namePanel = panelBox(Color.rgb(70, 72, 70));
        namePanel.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        TextView nameLabel = text("闹钟名字", 14, Ui.TEXT, Typeface.BOLD);
        namePanel.addView(nameLabel);
        nameInput = new EditText(this);
        nameInput.setHint("例如：起床 / 午休 / 会议前");
        nameInput.setTextColor(Ui.TEXT);
        nameInput.setHintTextColor(Color.rgb(184, 188, 184));
        nameInput.setTextSize(16);
        nameInput.setBackground(Ui.rounded(this, Color.rgb(42, 45, 45), 16, Color.argb(70, 255, 255, 255)));
        nameInput.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        namePanel.addView(nameInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        content.addView(namePanel, marginTop(Ui.dp(this, 14)));

        LinearLayout soundPanel = panelBox(Ui.PANEL_DARK);
        soundPanel.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        LinearLayout soundTop = horizontal();
        soundTop.setGravity(Gravity.CENTER_VERTICAL);
        soundTop.addView(text("铃声", 17, Ui.TEXT, Typeface.BOLD), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button preview = Ui.secondaryButton(this, "试听");
        preview.setOnClickListener(v -> soundPlayer.preview(selectedSoundIndex));
        soundTop.addView(preview, new LinearLayout.LayoutParams(Ui.dp(this, 82), Ui.dp(this, 44)));
        soundPanel.addView(soundTop);
        soundPanel.addView(soundGrid());
        content.addView(soundPanel, marginTop(Ui.dp(this, 14)));

        scrollView.addView(content);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1
        ));
        setContentView(root);
    }

    private void loadEditingAlarm() {
        if (editingId <= 0) return;
        AlarmItem item = AlarmStore.find(this, editingId);
        if (item == null) return;
        long seconds = item.durationSeconds;
        hoursPicker.setValue((int) (seconds / 3600));
        minutesPicker.setValue((int) ((seconds % 3600) / 60));
        secondsPicker.setValue((int) (seconds % 60));
        nameInput.setText(item.name == null ? "" : item.name);
        selectedSoundIndex = item.soundIndex;
    }

    private void saveAlarm() {
        long seconds = durationSeconds();
        if (seconds <= 0) {
            Toast.makeText(this, "请先选择时长", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!AlarmScheduler.canSchedule(this)) {
            Toast.makeText(this, "请允许精确闹钟权限", Toast.LENGTH_LONG).show();
            startActivity(AlarmScheduler.permissionIntent());
            return;
        }
        int id = editingId > 0 ? editingId : AlarmStore.nextId(this);
        AlarmScheduler.cancel(this, id);
        AlarmItem item = new AlarmItem(
                id,
                nameInput.getText() == null ? "" : nameInput.getText().toString().trim(),
                seconds,
                System.currentTimeMillis() + seconds * 1000L,
                selectedSoundIndex,
                true
        );
        AlarmStore.upsert(this, item);
        AlarmScheduler.schedule(this, item);
        AlarmKeepAliveService.start(this);
        Toast.makeText(this, editingId > 0 ? "闹钟已更新" : "闹钟已保存", Toast.LENGTH_SHORT).show();
        finish();
    }

    private GridLayout soundGrid() {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setPadding(0, Ui.dp(this, 12), 0, 0);
        for (int i = 0; i < AlarmSound.NAMES.length; i++) {
            int index = i;
            Button button = Ui.secondaryButton(this, AlarmSound.NAMES[i]);
            button.setTextSize(15);
            button.setOnClickListener(v -> {
                selectedSoundIndex = index;
                soundPlayer.preview(index);
            });
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = Ui.dp(this, 50);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
            grid.addView(button, params);
        }
        return grid;
    }

    private NumberPicker picker(int min, int max, int value) {
        NumberPicker picker = new NumberPicker(this);
        picker.setMinValue(min);
        picker.setMaxValue(max);
        picker.setValue(value);
        picker.setWrapSelectorWheel(true);
        picker.setTextSize(Ui.dp(this, 24));
        picker.setOnValueChangedListener((p, oldVal, newVal) -> updatePreview(true));
        return picker;
    }

    private LinearLayout pickerColumn(String label, NumberPicker picker) {
        LinearLayout box = Ui.root(this);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.TRANSPARENT);
        TextView text = text(label, 14, Ui.INK, Typeface.BOLD);
        text.setGravity(Gravity.CENTER);
        box.addView(text);
        box.addView(picker, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 162)));
        return box;
    }

    private void updatePreview(boolean feedback) {
        long seconds = durationSeconds();
        countdownView.setText(formatDurationClock(seconds));
        ringAtView.setText(seconds > 0 ? formatClock(System.currentTimeMillis() + seconds * 1000L) : "--:--");
        if (feedback && hapticTick != null) {
            hapticTick.tick();
        }
    }

    private long durationSeconds() {
        return hoursPicker.getValue() * 3600L + minutesPicker.getValue() * 60L + secondsPicker.getValue();
    }

    private String formatDurationClock(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format(Locale.CHINA, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private String formatClock(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(millis));
    }

    private TextView text(String value, int sp, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        view.setTypeface(Typeface.DEFAULT, style);
        return view;
    }

    private LinearLayout panelBox(int color) {
        LinearLayout box = Ui.root(this);
        box.setBackground(Ui.rounded(this, color, 22, Color.argb(42, 255, 255, 255)));
        return box;
    }

    private LinearLayout horizontal() {
        LinearLayout layout = Ui.root(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setBackgroundColor(Color.TRANSPARENT);
        return layout;
    }

    private LinearLayout.LayoutParams marginTop(int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = top;
        return params;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
    }
}
