package com.chargingalert.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.os.IBinder;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Watches the battery. Plays the voice alert at 20% or below and keeps the emoji wallpaper up to date. */
public class BatteryService extends Service {
    public static final String ACTION_REFRESH = "com.chargingalert.app.REFRESH";
    private static final String CHANNEL = "monitor";
    private static final int NOTIF_ID = 1;

    private NotificationManager nm;
    private ExecutorService exec;
    private BroadcastReceiver rx;
    private boolean alerted = false;
    private String lastKey = null;

    @Override
    public void onCreate() {
        super.onCreate();
        nm = getSystemService(NotificationManager.class);
        exec = Executors.newSingleThreadExecutor();
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "Battery monitor", NotificationManager.IMPORTANCE_LOW));
        }

        Intent sticky = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        Notification n = buildNotification(BatteryInfo.from(sticky));
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }

        rx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                handle(BatteryInfo.from(intent));
            }
        };
        Util.register(this, rx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_REFRESH.equals(intent.getAction())) {
            lastKey = null; // settings changed: redraw wallpaper
            Intent sticky = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            handle(BatteryInfo.from(sticky));
        }
        return START_STICKY;
    }

    private void handle(final BatteryInfo b) {
        nm.notify(NOTIF_ID, buildNotification(b));

        // Voice alert: once when battery drops to 20% or below (and not charging).
        boolean low = b.pct <= Prefs.LOW_LEVEL && !b.plugged;
        if (low) {
            if (!alerted && Prefs.voice(this)) {
                VoicePlayer.play(this, Prefs.lang(this));
                alerted = true;
            }
        } else {
            alerted = false; // armed again after charging / above 20%
        }

        // Emoji wallpaper / lock screen
        final boolean home = Prefs.home(this);
        final boolean lock = Prefs.lock(this);
        if (home || lock) {
            String key = b.mood() + "|" + b.bolt() + "|" + (b.pct / 5) + "|" + home + "|" + lock
                    + "|" + Prefs.uiLang(this);
            if (!key.equals(lastKey)) {
                lastKey = key;
                try {
                    final Context app = getApplicationContext();
                    exec.execute(new Runnable() {
                        @Override
                        public void run() {
                            WallpaperHelper.apply(app, b, home, lock);
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        } else {
            lastKey = null;
        }
    }

    private Notification buildNotification(BatteryInfo b) {
        Bitmap icon = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        EmojiRenderer.draw(new Canvas(icon), 64, 64, 50, b.mood(), b.bolt());
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_battery)
                .setLargeIcon(icon)
                .setContentTitle(S.t(this, "Charging Alert is running", "Charging Alert ચાલુ છે"))
                .setContentText(b.pct + "% • " + S.status(this, b))
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .build();
    }

    @Override
    public void onDestroy() {
        try {
            unregisterReceiver(rx);
        } catch (Exception ignored) {
        }
        exec.shutdown();
        VoicePlayer.stop();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
