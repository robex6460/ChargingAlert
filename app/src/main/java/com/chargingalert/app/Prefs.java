package com.chargingalert.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    public static final int LOW_LEVEL = 20;

    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("charging_alert", Context.MODE_PRIVATE);
    }

    public static boolean voice(Context c) { return sp(c).getBoolean("voice", true); }
    public static boolean home(Context c) { return sp(c).getBoolean("home", false); }
    public static boolean lock(Context c) { return sp(c).getBoolean("lock", false); }
    /** Voice alert language: "hi" = Hindi, "gu" = Gujarati */
    public static String lang(Context c) { return sp(c).getString("lang", "hi"); }
    /** App text language: "en" = English, "gu" = Gujarati */
    public static String uiLang(Context c) { return sp(c).getString("ui_lang", "en"); }

    public static void setVoice(Context c, boolean v) { sp(c).edit().putBoolean("voice", v).apply(); }
    public static void setHome(Context c, boolean v) { sp(c).edit().putBoolean("home", v).apply(); }
    public static void setLock(Context c, boolean v) { sp(c).edit().putBoolean("lock", v).apply(); }
    public static void setLang(Context c, String v) { sp(c).edit().putString("lang", v).apply(); }
    public static void setUiLang(Context c, String v) { sp(c).edit().putString("ui_lang", v).apply(); }
}
