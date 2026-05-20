package com.duration.alarm;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class VoiceAlarmActivity extends android.app.Activity {
    private static final String PREF = "voice_draft";
    private static final String KEY_TEXT = "text";
    private static final int PERMISSION_RECORD_AUDIO = 4001;
    private static final int CANCEL_DISTANCE_DP = 92;

    private EditText input;
    private TextView status;
    private TextView cancelZone;
    private Button micButton;
    private XunfeiIatClient iatClient;
    private boolean listenAfterPermission;
    private boolean recording;
    private boolean cancelArmed;
    private boolean discardCurrentResult;
    private float downY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        buildLayout();
        loadDraft();
    }

    private void buildLayout() {
        LinearLayout root = Ui.root(this);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 22), Ui.dp(this, 18), Ui.dp(this, 18));

        LinearLayout top = horizontal();
        top.setGravity(Gravity.CENTER_VERTICAL);
        Button close = Ui.secondaryButton(this, "退出");
        close.setOnClickListener(v -> confirmExit());
        TextView title = text("语音设置闹钟", 23, Ui.TEXT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        Button create = Ui.primaryButton(this, "生成");
        create.setOnClickListener(v -> createAlarms());
        top.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 82), Ui.dp(this, 46)));
        top.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(create, new LinearLayout.LayoutParams(Ui.dp(this, 82), Ui.dp(this, 46)));
        root.addView(top);

        TextView help = text("按住下方按钮说话，松手后转成文字。录音时上滑到红色区域，可以取消本次输入。", 14, Ui.MUTED, Typeface.NORMAL);
        help.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 12));
        root.addView(help);

        input = new EditText(this);
        input.setMinLines(5);
        input.setMaxLines(7);
        input.setGravity(Gravity.TOP);
        input.setTextColor(Ui.TEXT);
        input.setHintTextColor(Color.rgb(184, 188, 184));
        input.setHint("你可以说：\n帮我设置一个明天早上7:00起床的闹钟\n中午12:00提醒我吃饭\n25分钟之后提醒我休息\n......");
        input.setTextSize(16);
        input.setBackground(Ui.rounded(this, Ui.PANEL_DARK, 22, Color.argb(70, 255, 255, 255)));
        input.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        root.addView(input, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 220)));

        LinearLayout spacer = Ui.root(this);
        spacer.setBackgroundColor(Color.TRANSPARENT);
        root.addView(spacer, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        cancelZone = text("× 上滑到这里取消", 17, Color.WHITE, Typeface.BOLD);
        cancelZone.setGravity(Gravity.CENTER);
        cancelZone.setVisibility(View.INVISIBLE);
        cancelZone.setAlpha(0f);
        cancelZone.setBackground(Ui.rounded(this, Color.rgb(184, 72, 72), 999, Color.argb(55, 255, 255, 255)));
        root.addView(cancelZone, Ui.matchWrap(Ui.dp(this, 52)));

        status = text("按住说话", 14, Ui.MUTED, Typeface.BOLD);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));
        root.addView(status);

        micButton = Ui.primaryButton(this, "按住说话");
        micButton.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downY = event.getRawY();
                beginPress();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                updateCancelState(downY - event.getRawY());
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                endPress();
                return true;
            }
            return true;
        });
        root.addView(micButton, Ui.matchWrap(Ui.dp(this, 58)));

        setContentView(root);
    }

    private void beginPress() {
        recording = true;
        cancelArmed = false;
        discardCurrentResult = false;
        showCancelZone(false);
        pressMic(true);
        startListening();
    }

    private void updateCancelState(float dragUp) {
        if (!recording) return;
        boolean armed = dragUp > Ui.dp(this, CANCEL_DISTANCE_DP);
        if (armed != cancelArmed) {
            cancelArmed = armed;
            showCancelZone(armed);
            status.setText(armed ? "松手取消本次输入" : "松手后完成识别，上滑取消");
            if (armed) vibrateSoft();
        }
    }

    private void endPress() {
        if (!recording) return;
        recording = false;
        pressMic(false);
        if (cancelArmed) {
            discardCurrentResult = true;
            cancelListening();
            status.setText("已取消本次输入");
            showCancelZone(false);
            return;
        }
        showCancelZone(false);
        stopListening();
    }

    private void showCancelZone(boolean armed) {
        cancelZone.setVisibility(View.VISIBLE);
        cancelZone.animate()
                .alpha(recording ? 1f : 0f)
                .scaleX(armed ? 1.04f : 1f)
                .scaleY(armed ? 1.04f : 1f)
                .setDuration(90)
                .withEndAction(() -> {
                    if (!recording) cancelZone.setVisibility(View.INVISIBLE);
                })
                .start();
        cancelZone.setBackground(Ui.rounded(
                this,
                armed ? Color.rgb(204, 68, 66) : Color.rgb(118, 71, 72),
                999,
                Color.argb(55, 255, 255, 255)
        ));
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            listenAfterPermission = true;
            status.setText("需要开启麦克风权限");
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PERMISSION_RECORD_AUDIO);
            return;
        }
        cancelListening();
        status.setText("正在连接讯飞语音...");
        iatClient = new XunfeiIatClient(new XunfeiIatClient.Callback() {
            @Override
            public void onReady() {
                status.setText("可以开始说话了，上滑取消");
                vibrateReady();
            }

            @Override
            public void onText(String text) {
                if (discardCurrentResult) return;
                appendText(text);
                status.setText("已转成文字，可继续编辑");
                playSoftSuccessTone();
            }

            @Override
            public void onError(String message) {
                if (!discardCurrentResult) {
                    status.setText("识别失败，可以打字或再试一次");
                    Toast.makeText(VoiceAlarmActivity.this, message, Toast.LENGTH_LONG).show();
                }
                pressMic(false);
                iatClient = null;
            }

            @Override
            public void onDone() {
                if (!discardCurrentResult) {
                    status.setText("按住说话");
                }
                pressMic(false);
                iatClient = null;
            }
        });
        iatClient.start();
    }

    private void stopListening() {
        if (iatClient != null) {
            iatClient.finish();
            status.setText("正在识别...");
        }
    }

    private void cancelListening() {
        if (iatClient != null) {
            iatClient.cancel();
            iatClient = null;
        }
    }

    @Override
    protected void onDestroy() {
        cancelListening();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (listenAfterPermission) {
                    listenAfterPermission = false;
                    input.postDelayed(this::startListening, 180);
                }
            } else {
                listenAfterPermission = false;
                recording = false;
                showCancelZone(false);
                status.setText("麦克风权限未开启");
                Toast.makeText(this, "需要麦克风权限才能语音输入", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void pressMic(boolean pressed) {
        micButton.animate()
                .scaleX(pressed ? 0.94f : 1f)
                .scaleY(pressed ? 0.94f : 1f)
                .setDuration(90)
                .start();
        if (pressed) {
            status.setText("松手后完成识别，上滑取消");
        }
    }

    private void vibrateReady() {
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null) {
            vibrator.vibrate(VibrationEffect.createOneShot(45, 80));
        }
    }

    private void vibrateSoft() {
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null) {
            vibrator.vibrate(VibrationEffect.createOneShot(28, 55));
        }
    }

    private void playSoftSuccessTone() {
        new Thread(() -> {
            int sampleRate = 44100;
            double duration = 0.18;
            int count = (int) (sampleRate * duration);
            short[] samples = new short[count];
            for (int i = 0; i < count; i++) {
                double t = i / (double) sampleRate;
                double envelope = Math.sin(Math.PI * i / count);
                double wave = Math.sin(2.0 * Math.PI * 660.0 * t) * 0.18 * envelope;
                samples[i] = (short) (wave * Short.MAX_VALUE);
            }
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(samples.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            track.setVolume(0.28f);
            track.write(samples, 0, samples.length);
            track.play();
            try {
                Thread.sleep(260);
            } catch (InterruptedException ignored) {
            }
            track.release();
        }).start();
    }

    private void appendText(String text) {
        String current = input.getText().toString();
        if (!current.isEmpty() && !current.endsWith(" ") && !current.endsWith("，")) current += " ";
        input.setText(current + text);
        input.setSelection(input.getText().length());
    }

    private void createAlarms() {
        int count = NaturalLanguageAlarmParser.createAlarms(this, input.getText().toString());
        if (count <= 0) {
            Toast.makeText(this, "没有识别到可设置的时间", Toast.LENGTH_LONG).show();
            return;
        }
        clearDraft();
        Toast.makeText(this, "已创建 " + count + " 个闹钟", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmExit() {
        if (input.getText().toString().trim().isEmpty()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("保存已输入内容？")
                .setMessage("下次进入语音设置时可以继续编辑。")
                .setPositiveButton("保存", (dialog, which) -> {
                    saveDraft();
                    finish();
                })
                .setNegativeButton("不保存", (dialog, which) -> {
                    clearDraft();
                    finish();
                })
                .setNeutralButton("继续编辑", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        confirmExit();
    }

    private void loadDraft() {
        input.setText(getSharedPreferences(PREF, MODE_PRIVATE).getString(KEY_TEXT, ""));
        input.setSelection(input.getText().length());
    }

    private void saveDraft() {
        getSharedPreferences(PREF, MODE_PRIVATE).edit().putString(KEY_TEXT, input.getText().toString()).apply();
    }

    private void clearDraft() {
        getSharedPreferences(PREF, MODE_PRIVATE).edit().remove(KEY_TEXT).apply();
    }

    private TextView text(String value, int sp, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        view.setTypeface(Typeface.DEFAULT, style);
        return view;
    }

    private LinearLayout horizontal() {
        LinearLayout layout = Ui.root(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setBackgroundColor(Color.TRANSPARENT);
        return layout;
    }
}
