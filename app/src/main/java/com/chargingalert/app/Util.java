package com.chargingalert.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

final class Util {
    private Util() {}

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static Intent register(Context c, BroadcastReceiver r, IntentFilter f) {
        if (Build.VERSION.SDK_INT >= 33) {
            return c.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
        }
        return c.registerReceiver(r, f);
    }
}
