package com.chargingalert.app;

import android.content.Context;
import android.content.Intent;

public final class ServiceController {
    private ServiceController() {}

    /** Runs the monitor service while any feature is switched on; stops it when all are off. */
    public static void sync(Context ctx) {
        Context app = ctx.getApplicationContext();
        boolean any = Prefs.voice(app) || Prefs.home(app) || Prefs.lock(app);
        Intent i = new Intent(app, BatteryService.class);
        try {
            if (any) {
                i.setAction(BatteryService.ACTION_REFRESH);
                app.startForegroundService(i);
            } else {
                app.stopService(i);
            }
        } catch (Exception ignored) {
        }
    }
}
