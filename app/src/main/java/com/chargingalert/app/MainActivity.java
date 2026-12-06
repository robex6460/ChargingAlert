package com.chargingalert.app;

import android.Manifest;
import android.app.Activity;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int INK = 0xFF1B2A41;
    private static final int GREY = 0xFF5B6B80;

    private EmojiView emoji;
    private TextView pctText;
    private TextView moodText;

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
        sv.setBackgroundColor(0xFFEEF3F8);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(32), dp(16), dp(28));
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(sv);

        TextView title = text("Charging Alert", 28, true, INK);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView sub = text("चार्जिंग अलर्ट  •  ચાર્જિંગ એલર્ટ", 14, false, GREY);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        emoji = new EmojiView(this);
        root.addView(emoji, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(230)));

        pctText = text("--%", 40, true, INK);
        pctText.setGravity(Gravity.CENTER);
        root.addView(pctText);
        moodText = text("", 16, false, GREY);
        moodText.setGravity(Gravity.CENTER);
        root.addView(moodText);

        // ---- Voice alert card ----
        LinearLayout voiceCard = card(root);
        addSwitch(voiceCard, "वॉइस अलर्ट",
                "बैटरी 20% या उससे कम होने पर आवाज़ में बताएगा",
                Prefs.voice(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean on) {
                        Prefs.setVoice(MainActivity.this, on);
                        ServiceController.sync(MainActivity.this);
                    }
                });

        TextView langLabel = text("अलर्ट की भाषा  /  Alert language", 14, true, INK);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(14);
        voiceCard.addView(langLabel, llp);

        RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.HORIZONTAL);
        final RadioButton hi = radio("हिन्दी");
        final RadioButton gu = radio("ગુજરાતી");
        rg.addView(hi);
        rg.addView(gu);
        rg.check("gu".equals(Prefs.lang(this)) ? gu.getId() : hi.getId());
        rg.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                Prefs.setLang(MainActivity.this, id == gu.getId() ? "gu" : "hi");
                ServiceController.sync(MainActivity.this);
            }
        });
        voiceCard.addView(rg);

        Button test = new Button(this);
        test.setText("आवाज़ सुनें  (Test voice)");
        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VoicePlayer.play(MainActivity.this, Prefs.lang(MainActivity.this));
            }
        });
        voiceCard.addView(test);

        // ---- Emoji wallpaper card ----
        LinearLayout wpCard = card(root);
        wpCard.addView(text("इमोजी वॉलपेपर", 18, true, INK));
        addSwitch(wpCard, "होम स्क्रीन वॉलपेपर पर इमोजी",
                "फुल चार्ज = खुश, लो बैटरी = उदास",
                Prefs.home(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean on) {
                        Prefs.setHome(MainActivity.this, on);
                        if (!on) restoreAsync(WallpaperHelper.HOME);
                        ServiceController.sync(MainActivity.this);
                    }
                });
        addSwitch(wpCard, "लॉक स्क्रीन पर इमोजी",
                "लॉक स्क्रीन वॉलपेपर बदलकर दिखाएगा",
                Prefs.lock(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean on) {
                        Prefs.setLock(MainActivity.this, on);
                        if (!on) restoreAsync(WallpaperHelper.LOCK);
                        ServiceController.sync(MainActivity.this);
                    }
                });
        TextView note = text("बंद करने पर आपका पुराना वॉलपेपर वापस आ जाएगा (अगर फोन ने सेव करने दिया, "
                + "नहीं तो फोन का डिफ़ॉल्ट वॉलपेपर लगेगा).", 12, false, GREY);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(10);
        wpCard.addView(note, nlp);

        // ---- Reliability ----
        Button opt = new Button(this);
        opt.setText("बैकग्राउंड में पक्का चलने के लिए: बैटरी ऑप्टिमाइज़ेशन बंद करें");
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
        olp.topMargin = dp(16);
        root.addView(opt, olp);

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
        if (b.full) {
            moodText.setText("बैटरी फुल — मैं खुश हूँ!");
        } else if (mood == EmojiRenderer.SAD) {
            moodText.setText(b.plugged ? "बैटरी लो — चार्ज हो रहा है…" : "बैटरी लो — प्लीज़ चार्ज करो!");
        } else {
            moodText.setText(b.plugged ? "चार्ज हो रहा है…" : "बैटरी ठीक है");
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

    // ---------- small UI helpers ----------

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

    private RadioButton radio(String s) {
        RadioButton r = new RadioButton(this);
        r.setId(View.generateViewId());
        r.setText(s);
        r.setTextSize(17);
        r.setTextColor(INK);
        r.setPadding(dp(4), dp(8), dp(24), dp(8));
        return r;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(18));
        c.setBackground(bg);
        c.setElevation(dp(2));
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
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(l);
        row.addView(sw);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        parent.addView(row, lp);
    }
}
