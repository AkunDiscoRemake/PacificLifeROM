package org.pacificlife.ui;

/** WCAG 2.x contrast maths on ARGB ints. Pure Java so the design tokens can be checked on the PC. */
public final class Contrast {
    private Contrast() {}

    private static double channel(int c) {
        double s = c / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    /** Relative luminance of an OPAQUE colour (alpha ignored). */
    public static double luminance(int argb) {
        return 0.2126 * channel((argb >> 16) & 0xFF) + 0.7152 * channel((argb >> 8) & 0xFF) + 0.0722 * channel(argb & 0xFF);
    }

    /** Alpha-composites {@code fg} over an opaque {@code bg}. */
    public static int blend(int fg, int bg) {
        double a = ((fg >>> 24) & 0xFF) / 255.0;
        int r = (int) Math.round(((fg >> 16) & 0xFF) * a + ((bg >> 16) & 0xFF) * (1 - a));
        int g = (int) Math.round(((fg >> 8) & 0xFF) * a + ((bg >> 8) & 0xFF) * (1 - a));
        int b = (int) Math.round((fg & 0xFF) * a + (bg & 0xFF) * (1 - a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Contrast ratio 1..21 between two colours; a translucent {@code fg} is first composited over {@code bg}. */
    public static double ratio(int fg, int bg) {
        double l1 = luminance(blend(fg, bg)), l2 = luminance(bg | 0xFF000000);
        double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }
}
