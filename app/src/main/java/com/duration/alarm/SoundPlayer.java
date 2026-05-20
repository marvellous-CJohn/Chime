package com.duration.alarm;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

public class SoundPlayer {
    private static final int SAMPLE_RATE = 44100;
    private volatile boolean playing;
    private Thread thread;

    public void preview(int soundIndex) {
        stop();
        thread = new Thread(() -> playPattern(soundIndex, false), "preview-sound");
        thread.start();
    }

    public void loop(int soundIndex) {
        stop();
        playing = true;
        thread = new Thread(() -> {
            while (playing) {
                playPattern(soundIndex, true);
                sleep(180);
            }
        }, "alarm-sound");
        thread.start();
    }

    public void stop() {
        playing = false;
        if (thread != null) {
            thread.interrupt();
            thread = null;
        }
    }

    private void playPattern(int soundIndex, boolean loud) {
        double[] notes = AlarmSound.NOTES[Math.max(0, Math.min(soundIndex, AlarmSound.NOTES.length - 1))];
        for (double frequency : notes) {
            if (Thread.currentThread().isInterrupted()) return;
            if (frequency <= 0) {
                sleep(180);
            } else {
                playTone(frequency, 210, loud ? 0.72 : 0.36);
            }
            sleep(70);
        }
    }

    private void playTone(double frequency, int durationMs, double volume) {
        int sampleCount = SAMPLE_RATE * durationMs / 1000;
        short[] buffer = new short[sampleCount];
        for (int i = 0; i < sampleCount; i++) {
            double fade = Math.min(1.0, Math.min(i / 800.0, (sampleCount - i) / 1200.0));
            double sample = Math.sin(2.0 * Math.PI * i * frequency / SAMPLE_RATE);
            buffer[i] = (short) (sample * fade * volume * Short.MAX_VALUE);
        }

        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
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
        sleep(durationMs + 20);
        track.release();
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
