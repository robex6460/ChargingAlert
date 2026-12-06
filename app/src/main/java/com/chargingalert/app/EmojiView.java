package com.chargingalert.app;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.animation.OvershootInterpolator;

public class EmojiView extends View {
    private int mood = EmojiRenderer.OK;
    private boolean bolt = false;

    public EmojiView(Context context) {
        super(context);
    }

    public void setState(int newMood, boolean newBolt) {
        boolean moodChanged = newMood != mood;
        mood = newMood;
        bolt = newBolt;
        invalidate();
        if (moodChanged) {
            setScaleX(0.8f);
            setScaleY(0.8f);
            animate().scaleX(1f).scaleY(1f).setDuration(350)
                    .setInterpolator(new OvershootInterpolator()).start();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) / 2f * 0.78f;
        EmojiRenderer.draw(canvas, w / 2f, h / 2f, r, mood, bolt);
    }
}
