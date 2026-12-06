package com.chargingalert.app;

import android.content.Intent;
import android.os.BatteryManager;

public final class BatteryInfo {
    public final int pct;
    public final boolean plugged;
    public final boolean full;

    public BatteryInfo(int pct, boolean plugged, boolean full) {
        this.pct = pct;
        this.plugged = plugged;
        this.full = full;
    }

    public static BatteryInfo from(Intent i) {
        if (i == null) return new BatteryInfo(50, false, false);
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = (level < 0 || scale <= 0) ? 50 : Math.round(level * 100f / scale);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        boolean full = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100;
        return new BatteryInfo(pct, plugged, full);
    }

    /** Happy when full, sad when low (20% or below), otherwise normal. */
    public int mood() {
        if (full) return EmojiRenderer.HAPPY;
        if (pct <= Prefs.LOW_LEVEL) return EmojiRenderer.SAD;
        return EmojiRenderer.OK;
    }

    /** Green charging badge on the emoji. */
    public boolean bolt() {
        return plugged && !full;
    }

    public String statusHi() {
        if (full) return "बैटरी फुल";
        if (pct <= Prefs.LOW_LEVEL) return plugged ? "बैटरी लो • चार्ज हो रहा है" : "बैटरी लो";
        return plugged ? "चार्ज हो रहा है" : "बैटरी ठीक है";
    }
}
