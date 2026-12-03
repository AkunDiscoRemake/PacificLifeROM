package org.pacificlife.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Line icons drawn with Canvas on a 24x24 grid (rounded caps and joins). Original shapes, no external asset or icon font.
 * Each factory returns a Drawable tinted with the colour you pass, so an icon follows the theme.
 */
public final class Icons {
    private Icons() {}

    private interface Art { void draw(Canvas c, Paint p); }

    private static final class Glyph extends Drawable {
        private final Art art; private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(Art art, int color) {
            this.art = art;
            paint.setColor(color);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override public void draw(Canvas c) {
            int save = c.save();
            float s = Math.min(getBounds().width(), getBounds().height()) / 24f;
            c.translate(getBounds().left, getBounds().top);
            c.scale(s, s);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            art.draw(c, paint);
            c.restoreToCount(save);
        }
        @Override public void setAlpha(int a) { paint.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static Path poly(float... xy) {
        Path p = new Path();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        return p;
    }

    private static void dot(Canvas c, Paint p, float x, float y, float r) {
        Paint.Style s = p.getStyle();
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, r, p);
        p.setStyle(s);
    }

    public static Drawable folder(int color) {
        return new Glyph((c, p) -> { Path a = poly(2.5f, 6f, 9f, 6f, 11f, 8.5f, 21.5f, 8.5f, 21.5f, 19f, 2.5f, 19f); a.close(); c.drawPath(a, p); }, color);
    }
    /** A parcel: how an APK is shown in lists. */
    public static Drawable apk(int color) {
        return new Glyph((c, p) -> {
            Path a = poly(12f, 2.5f, 20f, 7f, 20f, 17f, 12f, 21.5f, 4f, 17f, 4f, 7f); a.close(); c.drawPath(a, p);
            c.drawPath(poly(4f, 7f, 12f, 11.5f, 20f, 7f), p);
            c.drawLine(12f, 11.5f, 12f, 21.5f, p);
        }, color);
    }
    public static Drawable history(int color) {
        return new Glyph((c, p) -> { c.drawCircle(12f, 12f, 9f, p); c.drawPath(poly(12f, 7f, 12f, 12f, 16f, 14.5f), p); }, color);
    }
    public static Drawable warning(int color) {
        return new Glyph((c, p) -> { Path a = poly(12f, 3f, 22f, 20f, 2f, 20f); a.close(); c.drawPath(a, p); c.drawLine(12f, 9f, 12f, 14f, p); dot(c, p, 12f, 17f, 1.1f); }, color);
    }
    public static Drawable check(int color) {
        return new Glyph((c, p) -> { c.drawCircle(12f, 12f, 9f, p); c.drawPath(poly(7.5f, 12.5f, 10.8f, 15.8f, 16.5f, 9.2f), p); }, color);
    }
    public static Drawable cpu(int color) {
        return new Glyph((c, p) -> {
            c.drawRoundRect(new RectF(6f, 6f, 18f, 18f), 2f, 2f, p);
            c.drawRect(new RectF(9.5f, 9.5f, 14.5f, 14.5f), p);
            for (float v : new float[]{9f, 12f, 15f}) { c.drawLine(v, 2.5f, v, 6f, p); c.drawLine(v, 18f, v, 21.5f, p); c.drawLine(2.5f, v, 6f, v, p); c.drawLine(18f, v, 21.5f, v, p); }
        }, color);
    }
    public static Drawable ram(int color) {
        return new Glyph((c, p) -> {
            c.drawRoundRect(new RectF(2.5f, 7f, 21.5f, 16f), 1.5f, 1.5f, p);
            for (float x : new float[]{7f, 12f, 17f}) c.drawLine(x, 10f, x, 13f, p);
            for (float x : new float[]{5f, 9f, 13f, 17f}) c.drawLine(x, 16f, x, 19f, p);
        }, color);
    }
    public static Drawable gpu(int color) {
        return new Glyph((c, p) -> { c.drawRoundRect(new RectF(2.5f, 6.5f, 21.5f, 17.5f), 2f, 2f, p); c.drawCircle(9f, 12f, 3.2f, p); c.drawLine(15f, 10f, 19f, 10f, p); c.drawLine(15f, 14f, 19f, 14f, p); }, color);
    }
    public static Drawable thermo(int color) {
        return new Glyph((c, p) -> { c.drawRoundRect(new RectF(9.5f, 2.5f, 14.5f, 15f), 2.5f, 2.5f, p); c.drawCircle(12f, 17.5f, 3.6f, p); c.drawLine(12f, 7f, 12f, 16f, p); }, color);
    }
    public static Drawable back(int color) {
        return new Glyph((c, p) -> { c.drawPath(poly(15f, 5f, 8f, 12f, 15f, 19f), p); }, color);
    }
    public static Drawable palette(int color) {
        return new Glyph((c, p) -> { c.drawCircle(12f, 12f, 9f, p); dot(c, p, 8.5f, 10f, 1.2f); dot(c, p, 12f, 7.5f, 1.2f); dot(c, p, 15.5f, 10f, 1.2f); dot(c, p, 12f, 15f, 1.8f); }, color);
    }
    public static Drawable windows(int color) {
        return new Glyph((c, p) -> { c.drawRoundRect(new RectF(3f, 4f, 21f, 20f), 2f, 2f, p); c.drawLine(3f, 8.5f, 21f, 8.5f, p); c.drawLine(12f, 8.5f, 12f, 20f, p); }, color);
    }
    public static Drawable code(int color) {
        return new Glyph((c, p) -> { c.drawPath(poly(8f, 7f, 3f, 12f, 8f, 17f), p); c.drawPath(poly(16f, 7f, 21f, 12f, 16f, 17f), p); c.drawLine(13.5f, 5f, 10.5f, 19f, p); }, color);
    }
}
