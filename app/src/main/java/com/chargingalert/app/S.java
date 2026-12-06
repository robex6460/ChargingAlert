package com.chargingalert.app;

import android.content.Context;

/** App text in English or Gujarati (chosen in the app). */
final class S {
    private S() {}

    static boolean gu(Context c) {
        return "gu".equals(Prefs.uiLang(c));
    }

    static String t(Context c, String en, String gu) {
        return gu(c) ? gu : en;
    }

    static String status(Context c, BatteryInfo b) {
        boolean g = gu(c);
        if (b.full) {
            return g ? "બેટરી ફુલ — હું ખુશ છું!" : "Battery full — I'm happy!";
        }
        if (b.pct <= Prefs.LOW_LEVEL) {
            if (b.plugged) {
                return g ? "બેટરી ઓછી છે — ચાર્જ થઈ રહી છે…" : "Battery low — charging…";
            }
            return g ? "બેટરી ઓછી છે — મને ચાર્જ કરો!" : "Battery low — please charge me!";
        }
        if (b.plugged) {
            return g ? "ચાર્જ થઈ રહ્યું છે…" : "Charging…";
        }
        return g ? "બેટરી બરાબર છે" : "Battery is fine";
    }

    /** Short label drawn on the wallpaper under the percentage. */
    static String wallpaperLabel(Context c, BatteryInfo b) {
        boolean g = gu(c);
        if (b.full) return g ? "બેટરી ફુલ" : "Battery full";
        if (b.pct <= Prefs.LOW_LEVEL) return g ? "બેટરી ઓછી" : "Battery low";
        if (b.plugged) return g ? "ચાર્જ થઈ રહ્યું છે" : "Charging";
        return g ? "બેટરી બરાબર" : "Battery OK";
    }
}
