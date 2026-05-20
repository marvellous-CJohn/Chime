package com.duration.alarm;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.VibrationEffect;
import android.os.Vibrator;

public class HapticTick {
    private static final int SAMPLE_RATE = 44100;
    private long lastTickAt;
    private final Context context;

    public HapticTick(Context context) {
        this.context = context.getApplicationContext();
    }

    public void tick() {
        long now = System.currentTimeMillis();
        if (now - lastTickAt < 45) return;
        lastTickAt = now;
        vibrate();
        new Thread(this::playTick, "picker-tick").start();
    }

    private void vibrate() {
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator == null) return;
        vibrator.vibrate(VibrationEffect.createOneShot(12, 42));
    }

    private void playTick() {
        int durationMs = 28;
        int count = SAMPLE_RATE * durationMs / 1000;
        short[] buffer = new short[count];
        double frequency = 1300;
        for (int i = 0; i < count; i++) {
            double fade = Math.min(1.0, Math.min(i / 120.0, (count - i) / 180.0));
            double sample = Math.sin(2.0 * Math.PI * i * frequency / SAMPLE_RATE);
            buffer[i] = (short) (sample * fade * 0.22 * Short.MAX_VALUE);
        }
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(buffer.length * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        track.write(buffer, 0, buffer.length);
        track.play();
        try {
            Thread.sleep(durationMs + 12);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        track.release();
    }
}
