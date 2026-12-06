package com.chargingalert.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Draws the emoji face with Canvas (no image files needed). */
public final class EmojiRenderer {
    public static final int SAD = 0, OK = 1, HAPPY = 2;
    private static final int DARK = 0xFF4A2F00;

    private EmojiRenderer() {}

    /** cx, cy = centre, r = face radius. bolt = show green charging badge. */
    public static void draw(Canvas c, float cx, float cy, float r, int mood, boolean bolt) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Face
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.4f, r * 1.5f,
                new int[]{0xFFFFF08A, 0xFFFFCB3D, 0xFFF39A1E},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * 0.04f);
        p.setColor(0x55B36B00);
        c.drawCircle(cx, cy, r - r * 0.02f, p);

        float ex = r * 0.36f;
        float ey = cy - r * 0.15f;
        p.setStrokeCap(Paint.Cap.ROUND);

        if (mood == HAPPY) {
            // closed laughing eyes  ^ ^
            p.setStyle(Paint.Style.STROKE);
            p.setColor(DARK);
            p.setStrokeWidth(r * 0.09f);
            c.drawArc(new RectF(cx - ex - r * 0.14f, ey - r * 0.10f, cx - ex + r * 0.14f, ey + r * 0.16f), 200, 140, false, p);
            c.drawArc(new RectF(cx + ex - r * 0.14f, ey - r * 0.10f, cx + ex + r * 0.14f, ey + r * 0.16f), 200, 140, false, p);

            // blush
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x66FF5A5F);
            c.drawCircle(cx - r * 0.60f, cy + r * 0.10f, r * 0.13f, p);
            c.drawCircle(cx + r * 0.60f, cy + r * 0.10f, r * 0.13f, p);

            // big open smile with teeth + tongue
            float top = cy + r * 0.20f;
            Path m = new Path();
            m.moveTo(cx - r * 0.50f, top);
            m.lineTo(cx + r * 0.50f, top);
            m.quadTo(cx, cy + r * 1.06f, cx - r * 0.50f, top);
            m.close();
            p.setColor(DARK);
            c.drawPath(m, p);
            c.save();
            c.clipPath(m);
            p.setColor(0xFFFFFFFF);
            c.drawRect(cx - r * 0.50f, top, cx + r * 0.50f, top + r * 0.12f, p);
            p.setColor(0xFFFF7A8A);
            c.drawCircle(cx, cy + r * 0.72f, r * 0.22f, p);
            c.restore();
        } else {
            // round eyes
            p.setStyle(Paint.Style.FILL);
            p.setColor(DARK);
            float er = r * 0.095f;
            c.drawCircle(cx - ex, ey, er, p);
            c.drawCircle(cx + ex, ey, er, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(cx - ex + er * 0.3f, ey - er * 0.3f, er * 0.35f, p);
            c.drawCircle(cx + ex + er * 0.3f, ey - er * 0.3f, er * 0.35f, p);

            p.setStyle(Paint.Style.STROKE);
            p.setColor(DARK);
            if (mood == SAD) {
                // worried eyebrows
                p.setStrokeWidth(r * 0.07f);
                c.drawLine(cx - ex - r * 0.16f, ey - r * 0.17f, cx - ex + r * 0.12f, ey - r * 0.30f, p);
                c.drawLine(cx + ex + r * 0.16f, ey - r * 0.17f, cx + ex - r * 0.12f, ey - r * 0.30f, p);
                // frown
                p.setStrokeWidth(r * 0.09f);
                c.drawArc(new RectF(cx - r * 0.34f, cy + r * 0.38f, cx + r * 0.34f, cy + r * 0.80f), 205, 130, false, p);
                // tears
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF4FC3F7);
                drawTear(c, p, cx - ex - r * 0.02f, ey + r * 0.30f, r);
                drawTear(c, p, cx + ex + r * 0.02f, ey + r * 0.30f, r);
            } else {
                // gentle smile
                p.setStrokeWidth(r * 0.08f);
                c.drawArc(new RectF(cx - r * 0.40f, cy + r * 0.05f, cx + r * 0.40f, cy + r * 0.55f), 20, 140, false, p);
            }
        }

        if (bolt) {
            float b = r * 0.34f;
            float bx = cx + r * 0.78f;
            float by = cy + r * 0.78f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF2ECC71);
            c.drawCircle(bx, by, b, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * 0.05f);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(bx, by, b, p);
            Path z = new Path();
            z.moveTo(bx + 0.10f * b, by - 0.70f * b);
            z.lineTo(bx - 0.45f * b, by + 0.10f * b);
            z.lineTo(bx - 0.02f * b, by + 0.10f * b);
            z.lineTo(bx - 0.12f * b, by + 0.70f * b);
            z.lineTo(bx + 0.45f * b, by - 0.15f * b);
            z.lineTo(bx + 0.02f * b, by - 0.15f * b);
            z.close();
            p.setStyle(Paint.Style.FILL);
            c.drawPath(z, p);
        }
    }

    private static void drawTear(Canvas c, Paint p, float x, float y, float r) {
        Path t = new Path();
        t.moveTo(x, y - r * 0.14f);
        t.cubicTo(x + r * 0.12f, y + r * 0.02f, x + r * 0.10f, y + r * 0.20f, x, y + r * 0.20f);
        t.cubicTo(x - r * 0.10f, y + r * 0.20f, x - r * 0.12f, y + r * 0.02f, x, y - r * 0.14f);
        t.close();
        c.drawPath(t, p);
    }
}
