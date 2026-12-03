package org.pacificlife.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Small component kit for the PacificLifeROM look. Everything is drawn from the {@link Theme} tokens, in code, so there is
 * no font, bitmap or vector asset from anyone else. Sizes assume a panel seen in VR through a controller pointer:
 * big type and big touch targets (a button is never shorter than 64 dp).
 */
public final class Ui {
    private Ui() {}

    public enum Tone { ACCENT, ACCENT2, GOOD, WARN, BAD, NEUTRAL }
    public enum Style {
        METRIC(38f, true, false), TITLE(28f, true, false), HEADING(20f, true, false), BODY(17f, false, false), CAPTION(14f, false, true);
        final float sp; final boolean bold, secondary;
        Style(float sp, boolean bold, boolean secondary) { this.sp = sp; this.bold = bold; this.secondary = secondary; }
    }

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static int toneColor(Theme t, Tone tone) {
        switch (tone) {
            case ACCENT: return t.accent;
            case ACCENT2: return t.accent2;
            case GOOD: return t.good;
            case WARN: return t.warn;
            case BAD: return t.bad;
            default: return t.textSecondary;
        }
    }

    public static GradientDrawable page(Theme t) {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t.bgTop, t.bgBottom});
    }

    public static GradientDrawable glass(Context c, Theme t, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(t.cardFill);
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(Math.max(1, dp(c, 1)), t.cardStroke);
        return d;
    }

    /** LinearLayout params with a fluent weight setter. */
    public static final class LP extends LinearLayout.LayoutParams {
        LP(int w, int h) { super(w, h); }
        public LP weightOf(float weight) { this.weight = weight; return this; }
    }

    public static LP lp(Context c, int w, int h, float l, float tp, float r, float b) {
        LP p = new LP(w, h);
        p.setMargins(dp(c, l), dp(c, tp), dp(c, r), dp(c, b));
        return p;
    }

    public static LinearLayout card(Context c, Theme t) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(glass(c, t, t.cardRadiusDp));
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static TextView text(Context c, Theme t, CharSequence s, Style st) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(st.sp);
        v.setTextColor(st.secondary ? t.textSecondary : t.textPrimary);
        v.setTypeface(st.bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        v.setIncludeFontPadding(false);
        return v;
    }

    public static TextView colored(Context c, Theme t, CharSequence s, Style st, Tone tone) {
        TextView v = text(c, t, s, st);
        v.setTextColor(toneColor(t, tone));
        return v;
    }

    /** Small status label: dark text on a filled rounded tone. */
    public static TextView pill(Context c, Theme t, CharSequence s, Tone tone) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(13f);
        v.setMaxLines(1);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(tone == Tone.NEUTRAL ? t.textPrimary : t.onAccent);
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(c, 999));
        d.setColor(tone == Tone.NEUTRAL ? t.cardFill : toneColor(t, tone));
        if (tone == Tone.NEUTRAL) d.setStroke(Math.max(1, dp(c, 1)), t.cardStroke);
        v.setBackground(d);
        v.setPadding(dp(c, 12), dp(c, 5), dp(c, 12), dp(c, 5));
        v.setGravity(Gravity.CENTER);
        return v;
    }

    /** Big, easy-to-hit button. Primary = filled accent; secondary = glass with accent text. */
    public static TextView button(Context c, Theme t, CharSequence s, boolean primary, View.OnClickListener l) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(18f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(c, 64));
        v.setMinWidth(dp(c, 140));
        v.setPadding(dp(c, 28), dp(c, 12), dp(c, 28), dp(c, 12));
        if (primary) {
            GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{t.accent, t.accent2});
            d.setCornerRadius(dp(c, 999));
            v.setBackground(d);
            v.setTextColor(t.onAccent);
        } else {
            v.setBackground(glass(c, t, 999));
            v.setTextColor(t.accent);
        }
        v.setClickable(true);
        if (l != null) v.setOnClickListener(l);
        return v;
    }

    public static ImageView icon(Context c, Drawable d, int sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(d);
        v.setLayoutParams(new ViewGroup.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** Title row: icon tile, title, subtitle and an optional trailing view (e.g. a theme switch). */
    public static LinearLayout header(Context c, Theme t, Drawable ic, CharSequence title, CharSequence subtitle, View trailing) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tile = new LinearLayout(c);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(glass(c, t, 18));
        tile.addView(icon(c, ic, 32));
        row.addView(tile, new LinearLayout.LayoutParams(dp(c, 56), dp(c, 56)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(c, t, title, Style.TITLE));
        if (subtitle != null && subtitle.length() > 0) col.addView(text(c, t, subtitle, Style.CAPTION), lp(c, -2, -2, 0, 4, 0, 0));
        row.addView(col, lp(c, 0, -2, 16, 0, 0, 0).weightOf(1f));
        if (trailing != null) row.addView(trailing);
        return row;
    }

    /** Horizontal meter: glass track and a tone-coloured fill. {@code fraction} is clamped to 0..1. */
    public static View bar(Context c, Theme t, float fraction, Tone tone) {
        final float f = Math.max(0f, Math.min(1f, Float.isNaN(fraction) ? 0f : fraction));
        final int track = t.cardFill, fill = toneColor(t, tone), stroke = t.cardStroke;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final int barHeight = dp(c, 12);
        View v = new View(c) {
            // View.onMeasure would hand a wrap_content view ALL the offered height; a meter must be exactly barHeight tall.
            @Override protected void onMeasure(int wSpec, int hSpec) {
                setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(), wSpec), barHeight);
            }
            @Override protected void onDraw(Canvas cv) {
                float h = getHeight(), r = h / 2f;
                RectF all = new RectF(0, 0, getWidth(), h);
                p.setStyle(Paint.Style.FILL); p.setColor(track); cv.drawRoundRect(all, r, r, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, h / 14f)); p.setColor(stroke); cv.drawRoundRect(all, r, r, p);
                if (f > 0f) {
                    p.setStyle(Paint.Style.FILL); p.setColor(fill);
                    cv.drawRoundRect(new RectF(0, 0, Math.max(h, getWidth() * f), h), r, r, p);
                }
            }
        };
        v.setMinimumHeight(dp(c, 12));   // a plain View reports no height of its own, so wrap_content would give 0
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(c, 12)));
        return v;
    }
}
