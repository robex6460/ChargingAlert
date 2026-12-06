package com.chargingalert.app;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int INK = 0xFF0F172A;
    private static final int GREY = 0xFF64748B;
    private static final int ACCENT = 0xFF2563EB;
    private static final int PAGE_BG = 0xFFF1F5F9;

    private EmojiView emoji;
    private TextView pctText;
    private TextView statusText;
    private BarView bar;
    private GradientDrawable heroBg;
    private int lastMood = -99;

    private interface Pick {
        void on(int index);
    }

    private final BroadcastReceiver batteryRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            showBattery(BatteryInfo.from(i));
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(PAGE_BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        sv.addView(page, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(sv);

        // ---------- Hero (changes colour with the battery mood) ----------
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(20), dp(40), dp(20), dp(28));
        heroBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF1D4ED8, 0xFF38BDF8});
        float rr = dp(32);
        heroBg.setCornerRadii(new float[]{0, 0, 0, 0, rr, rr, rr, rr});
        hero.setBackground(heroBg);

        TextView title = text("Charging Alert", 24, true, 0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        hero.addView(title);
        TextView sub = text(S.t(this, "Smart battery voice alerts", "સ્માર્ટ બેટરી વૉઇસ એલર્ટ"),
                13, false, 0xCCFFFFFF);
        sub.setGravity(Gravity.CENTER);
        hero.addView(sub);

        emoji = new EmojiView(this);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
        elp.topMargin = dp(8);
        hero.addView(emoji, elp);

        pctText = text("--%", 52, true, 0xFFFFFFFF);
        pctText.setGravity(Gravity.CENTER);
        hero.addView(pctText);

        bar = new BarView(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(12));
        blp.setMargins(dp(28), dp(8), dp(28), 0);
        hero.addView(bar, blp);

        statusText = text("", 16, true, 0xFFFFFFFF);
        statusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(14);
        hero.addView(statusText, slp);

        page.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), dp(28));
        page.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- Voice alert card ----------
        LinearLayout voiceCard = card(content);
        voiceCard.addView(sectionTitle(S.t(this, "VOICE ALERT", "વૉઇસ એલર્ટ")));
        addSwitch(voiceCard,
                S.t(this, "Low battery voice alert", "ઓછી બેટરીનો વૉઇસ એલર્ટ"),
                S.t(this, "Speaks when battery is 20% or below", "બેટરી 20% કે તેથી ઓછી થાય ત્યારે બોલશે"),
                Prefs.voice(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean on) {
                        Prefs.setVoice(MainActivity.this, on);
                        ServiceController.sync(MainActivity.this);
                    }
                });

        TextView voiceLangLabel = text(
                S.t(this, "Alert voice language", "એલર્ટ અવાજની ભાષા"), 14, true, INK);
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vl.topMargin = dp(16);
        voiceCard.addView(voiceLangLabel, vl);
        addSegmented(voiceCard,
                new String[]{S.t(this, "Hindi", "હિન્દી"), S.t(this, "Gujarati", "ગુજરાતી")},
                "gu".equals(Prefs.lang(this)) ? 1 : 0,
                new Pick() {
                    @Override
                    public void on(int i) {
                        Prefs.setLang(MainActivity.this, i == 1 ? "gu" : "hi");
                    }
                });

        TextView test = pill(S.t(this, "▶  Test voice", "▶  અવાજ સાંભળો"), true);
        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VoicePlayer.play(MainActivity.this, Prefs.lang(MainActivity.this));
            }
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(14);
        voiceCard.addView(test, tlp);

        // ---------- Emoji on screen card ----------
        LinearLayout wpCard = card(content);
        wpCard.addView(sectionTitle(S.t(this, "EMOJI ON SCREEN", "સ્ક્રીન પર ઇમોજી")));
        addSwitch(wpCard,
                S.t(this, "Home screen wallpaper", "હોમ સ્ક્રીન વૉલપેપર"),
                S.t(this, "Happy when full, sad when low", "ફુલ હોય ત્યારે ખુશ, ઓછી બેટરીએ ઉદાસ"),
                Prefs.home(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean on) {
                        Prefs.setHome(MainActivity.this, on);
                        if (!on) restoreAsync(WallpaperHelper.HOME);
                        ServiceController.sync(MainActivity.this);
                    }
                });
        addSwitch(wpCard,
                S.t(this, "Lock screen", "લૉક સ્ક્રીન"),
                S.t(this, "Shows the emoji on your lock screen", "લૉક સ્ક્રીન પર ઇમોજી દેખાશે"),
                Prefs.lock(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean on) {
                        Prefs.setLock(MainActivity.this, on);
                        if (!on) restoreAsync(WallpaperHelper.LOCK);
                        ServiceController.sync(MainActivity.this);
                    }
                });
        TextView note = text(S.t(this,
                "Switching off brings back your old wallpaper (or the phone's default if it could not be saved).",
                "સ્વિચ બંધ કરવાથી તમારું જૂનું વૉલપેપર પાછું આવશે (સેવ ન થયું હોય તો ફોનનું ડિફૉલ્ટ)."),
                12, false, GREY);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(12);
        wpCard.addView(note, nlp);

        // ---------- App language card ----------
        LinearLayout langCard = card(content);
        langCard.addView(sectionTitle(S.t(this, "LANGUAGE", "ભાષા")));
        langCard.addView(text(S.t(this, "App text", "ઍપનું લખાણ"), 14, true, INK));
        addSegmented(langCard,
                new String[]{"English", "ગુજરાતી"},
                S.gu(this) ? 1 : 0,
                new Pick() {
                    @Override
                    public void on(int i) {
                        Prefs.setUiLang(MainActivity.this, i == 1 ? "gu" : "en");
                        ServiceController.sync(MainActivity.this);
                        recreate();
                    }
                });

        // ---------- Keep running ----------
        TextView opt = pill(S.t(this, "Keep running in background", "બૅકગ્રાઉન્ડમાં ચાલુ રાખો"), false);
        opt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                } catch (Exception ignored) {
                }
            }
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        olp.topMargin = dp(20);
        content.addView(opt, olp);
        TextView hint = text(S.t(this,
                "Find Charging Alert in the list and set it to \"Not optimized\" so your phone doesn't stop it.",
                "લિસ્ટમાં Charging Alert શોધીને \"Not optimized\" કરો, જેથી ફોન તેને બંધ ન કરે."),
                12, false, GREY);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(8);
        content.addView(hint, hlp);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        ServiceController.sync(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Intent sticky = Util.register(this, batteryRx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (sticky != null) showBattery(BatteryInfo.from(sticky));
    }

    @Override
    protected void onStop() {
        try {
            unregisterReceiver(batteryRx);
        } catch (Exception ignored) {
        }
        super.onStop();
    }

    private void showBattery(BatteryInfo b) {
        int mood = b.mood();
        emoji.setState(mood, b.bolt());
        pctText.setText(b.pct + "%");
        bar.set(b.pct);
        statusText.setText(S.status(this, b));
        if (mood != lastMood) {
            lastMood = mood;
            int top;
            int bottom;
            if (mood == EmojiRenderer.SAD) {
                top = 0xFF9F1239;
                bottom = 0xFFF43F5E;
            } else if (mood == EmojiRenderer.HAPPY) {
                top = 0xFF047857;
                bottom = 0xFF34D399;
            } else {
                top = 0xFF1D4ED8;
                bottom = 0xFF38BDF8;
            }
            heroBg.setColors(new int[]{top, bottom});
            getWindow().setStatusBarColor(top);
        }
    }

    private void restoreAsync(final String which) {
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                WallpaperHelper.restore(app, which);
            }
        }).start();
    }

    // ---------- UI helpers ----------

    private int dp(int v) {
        return Util.dp(this, v);
    }

    private TextView text(String s, int sp, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView sectionTitle(String s) {
        TextView t = text(s, 12, true, ACCENT);
        t.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(18));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(22));
        c.setBackground(bg);
        c.setElevation(dp(3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        parent.addView(c, lp);
        return c;
    }

    private void addSwitch(LinearLayout parent, String title, String subtitle, boolean checked,
                           CompoundButton.OnCheckedChangeListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title, 16, true, INK));
        texts.addView(text(subtitle, 12, false, GREY));
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{ACCENT, 0xFFF8FAFC}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{0x662563EB, 0xFFCBD5E1}));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(l);
        row.addView(sw);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        parent.addView(row, lp);
    }

    /** Pill-shaped two-option selector. */
    private void addSegmented(LinearLayout parent, final String[] labels, int selected, final Pick pick) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setPadding(dp(4), dp(4), dp(4), dp(4));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFE8EDF3);
        bg.setCornerRadius(dp(24));
        box.setBackground(bg);

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView t = text(labels[i], 15, true, INK);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(11), dp(8), dp(11));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    styleSegments(box, idx);
                    pick.on(idx);
                }
            });
            box.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        styleSegments(box, selected);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        parent.addView(box, lp);
    }

    private void styleSegments(LinearLayout box, int selected) {
        for (int i = 0; i < box.getChildCount(); i++) {
            TextView t = (TextView) box.getChildAt(i);
            if (i == selected) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(ACCENT);
                g.setCornerRadius(dp(20));
                t.setBackground(g);
                t.setTextColor(0xFFFFFFFF);
            } else {
                t.setBackground(null);
                t.setTextColor(INK);
            }
        }
    }

    private TextView pill(String label, boolean filled) {
        TextView t = text(label, 16, true, filled ? 0xFFFFFFFF : ACCENT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(14), dp(16), dp(14));
        t.setClickable(true);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(28));
        if (filled) {
            g.setColor(ACCENT);
        } else {
            g.setColor(0xFFFFFFFF);
            g.setStroke(dp(2), ACCENT);
        }
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), g, null));
        return t;
    }

    /** Thin rounded battery level bar. */
    private static class BarView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int pct = 0;

        BarView(Context c) {
            super(c);
        }

        void set(int v) {
            pct = Math.max(0, Math.min(100, v));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            p.setColor(0x44FFFFFF);
            c.drawRoundRect(0, 0, w, h, h / 2f, h / 2f, p);
            p.setColor(0xFFFFFFFF);
            c.drawRoundRect(0, 0, Math.max(h, w * pct / 100f), h, h / 2f, h / 2f, p);
        }
    }
}
