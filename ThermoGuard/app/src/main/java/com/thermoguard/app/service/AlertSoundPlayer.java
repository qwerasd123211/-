package com.thermoguard.app.service;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

public class AlertSoundPlayer {
    private static final String TAG = "AlertSoundPlayer";

    private static final int SAMPLE_RATE = 44100;
    private static final double BEEP_FREQ = 800.0;
    private static final int BEEP_MS = 200;
    private static final int SILENCE_MS = 200;
    private static final double AMPLITUDE = 0.8;
    private static final long AUTO_STOP_MS = 30_000; // 30秒自动停止

    private AudioTrack audioTrack;
    private Thread playThread;
    private volatile boolean playing;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable autoStopTask;

    public synchronized void start() {
        // 如果已经在响，先停掉旧的声音，新的告警重新开始响
        stop();

        int bufferSize = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT);

        audioTrack = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(Math.max(bufferSize, 4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();

        playing = true;
        playThread = new Thread(this::playLoop, "AlertSoundPlayer");
        playThread.start();

        // 30秒后自动停止，防止一直响
        autoStopTask = () -> {
            Log.d(TAG, "Auto-stop after " + (AUTO_STOP_MS / 1000) + "s");
            stop();
        };
        handler.postDelayed(autoStopTask, AUTO_STOP_MS);

        Log.d(TAG, "Alarm sound started (auto-stop in " + (AUTO_STOP_MS / 1000) + "s)");
    }

    public synchronized void stop() {
        playing = false;
        if (autoStopTask != null) {
            handler.removeCallbacks(autoStopTask);
            autoStopTask = null;
        }
        if (playThread != null) {
            playThread.interrupt();
            playThread = null;
        }
        if (audioTrack != null) {
            try {
                audioTrack.stop();
                audioTrack.release();
            } catch (IllegalStateException e) {
                // already released
            }
            audioTrack = null;
        }
        Log.d(TAG, "Alarm sound stopped");
    }

    public boolean isPlaying() {
        return playing;
    }

    private void playLoop() {
        int beepSamples = (int) (SAMPLE_RATE * BEEP_MS / 1000.0);
        int silenceSamples = (int) (SAMPLE_RATE * SILENCE_MS / 1000.0);
        int totalSamples = beepSamples + silenceSamples;
        short[] buffer = new short[totalSamples];

        for (int i = 0; i < beepSamples; i++) {
            double angle = 2.0 * Math.PI * BEEP_FREQ * i / SAMPLE_RATE;
            buffer[i] = (short) (Short.MAX_VALUE * AMPLITUDE * Math.sin(angle));
        }
        for (int i = beepSamples; i < totalSamples; i++) {
            buffer[i] = 0;
        }

        try {
            audioTrack.play();
            while (playing && !Thread.currentThread().isInterrupted()) {
                int written = audioTrack.write(buffer, 0, totalSamples);
                if (written < 0) break;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error playing alarm", e);
        }
    }
}
