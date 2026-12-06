package com.chargingalert.app;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.ParcelFileDescriptor;
import android.util.DisplayMetrics;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Puts the emoji on the home wallpaper and/or lock screen wallpaper, and restores them. */
public final class WallpaperHelper {
    public static final String HOME = "home";
    public static final String LOCK = "lock";

    private WallpaperHelper() {}

    private static int flag(String name) {
        return HOME.equals(name) ? WallpaperManager.FLAG_SYSTEM : WallpaperManager.FLAG_LOCK;
    }

    public static Bitmap render(Context ctx, BatteryInfo b) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int w = dm.widthPixels;
        int h = dm.heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        int mood = b.mood();

        int top;
        int bottom;
        if (mood == EmojiRenderer.SAD) {
            top = 0xFF1B1F3B;
            bottom = 0xFF6B2A4A;
        } else if (mood == EmojiRenderer.HAPPY) {
            top = 0xFF0B3D2E;
            bottom = 0xFF22A06B;
        } else {
            top = 0xFF0F2027;
            bottom = 0xFF2C5364;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);

        float r = Math.min(w, h) * 0.30f;
        float cy = h * 0.46f;
        EmojiRenderer.draw(c, w / 2f, cy, r, mood, b.bolt());

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(r * 0.55f);
        c.drawText(b.pct + "%", w / 2f, cy + r * 1.65f, p);

        p.setTypeface(Typeface.DEFAULT);
        p.setTextSize(r * 0.20f);
        p.setColor(0xCCFFFFFF);
        c.drawText(label(ctx, b), w / 2f, cy + r * 1.65f + r * 0.30f, p);
        return bmp;
    }

    private static String label(Context ctx, BatteryInfo b) {
        boolean gu = "gu".equals(Prefs.lang(ctx));
        if (b.full) return gu ? "બેટરી ફુલ" : "बैटरी फुल";
        if (b.pct <= Prefs.LOW_LEVEL) return gu ? "બેટરી લો" : "बैटरी लो";
        if (b.plugged) return gu ? "ચાર્જ થઈ રહ્યું છે" : "चार्ज हो रहा है";
        return gu ? "બેટરી બરાબર છે" : "बैटरी ठीक है";
    }

    public static synchronized void apply(Context ctx, BatteryInfo b, boolean home, boolean lock) {
        try {
            WallpaperManager wm = WallpaperManager.getInstance(ctx);
            Bitmap bmp = render(ctx, b);
            if (home) {
                backup(ctx, wm, HOME);
                wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM);
            }
            if (lock) {
                backup(ctx, wm, LOCK);
                wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK);
            }
            bmp.recycle();
        } catch (Throwable ignored) {
        }
    }

    /** Save the user's current wallpaper once, before we replace it the first time. */
    private static void backup(Context ctx, WallpaperManager wm, String name) {
        SharedPreferences sp = Prefs.sp(ctx);
        if (sp.getBoolean("applied_" + name, false)) return;
        File f = new File(ctx.getFilesDir(), "orig_" + name + ".img");
        f.delete();
        try (ParcelFileDescriptor pfd = wm.getWallpaperFile(flag(name))) {
            if (pfd != null) {
                try (InputStream in = new FileInputStream(pfd.getFileDescriptor());
                     OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
            }
        } catch (Throwable ignored) {
            f.delete();
        }
        sp.edit().putBoolean("applied_" + name, true).apply();
    }

    /** Switch off: put the old wallpaper back (or the phone default if it could not be saved). */
    public static synchronized void restore(Context ctx, String name) {
        SharedPreferences sp = Prefs.sp(ctx);
        if (!sp.getBoolean("applied_" + name, false)) return;
        WallpaperManager wm = WallpaperManager.getInstance(ctx);
        File f = new File(ctx.getFilesDir(), "orig_" + name + ".img");
        boolean ok = false;
        if (f.exists() && f.length() > 0) {
            try (InputStream in = new FileInputStream(f)) {
                wm.setStream(in, null, true, flag(name));
                ok = true;
            } catch (Throwable ignored) {
            }
        }
        if (!ok) {
            try {
                wm.clear(flag(name));
            } catch (Throwable ignored) {
            }
        }
        f.delete();
        sp.edit().putBoolean("applied_" + name, false).apply();
    }
}
