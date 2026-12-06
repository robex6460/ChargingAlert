package com.chargingalert.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;

/** Plays the Hindi or Gujarati voice alert (res/raw). */
public final class VoicePlayer {
    private static MediaPlayer current;

    private VoicePlayer() {}

    public static synchronized void play(Context ctx, String lang) {
        stop();
        int res = "gu".equals(lang) ? R.raw.alert_gujarati : R.raw.alert_hindi;
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build();
        MediaPlayer mp = MediaPlayer.create(ctx.getApplicationContext(), res, attrs,
                AudioManager.AUDIO_SESSION_ID_GENERATE);
        if (mp == null) return;
        mp.setOnCompletionListener(m -> {
            synchronized (VoicePlayer.class) {
                m.release();
                if (current == m) current = null;
            }
        });
        current = mp;
        mp.start();
    }

    public static synchronized void stop() {
        if (current != null) {
            try {
                current.release();
            } catch (Exception ignored) {
            }
            current = null;
        }
    }
}
