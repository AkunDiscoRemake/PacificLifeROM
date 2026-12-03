package org.pacificlife.ui;

/**
 * Colour tokens of the two PacificLifeROM looks. Original design: no Apple or Meta asset, font, icon or name is used.
 *  GLASS     translucent dark panes, cool cyan accent, calm.
 *  SPECTRUM  saturated gradients, magenta/yellow accents, playful.
 * Every text/background pair is checked by ContrastTest (WCAG AA: 4.5:1 for text, 3:1 for large text and UI shapes).
 */
public final class Theme {
    public final String name;
    public final int bgTop, bgBottom;          // page gradient (opaque)
    public final int cardFill, cardStroke;      // translucent glass over the page
    public final int textPrimary, textSecondary;
    public final int accent, accent2, onAccent; // onAccent = text/icon colour placed ON accent, accent2, good, warn, bad
    public final int good, warn, bad;
    public final float cardRadiusDp;

    private Theme(String name, int bgTop, int bgBottom, int cardFill, int cardStroke, int textPrimary, int textSecondary,
                  int accent, int accent2, int onAccent, int good, int warn, int bad, float cardRadiusDp) {
        this.name = name; this.bgTop = bgTop; this.bgBottom = bgBottom; this.cardFill = cardFill; this.cardStroke = cardStroke;
        this.textPrimary = textPrimary; this.textSecondary = textSecondary; this.accent = accent; this.accent2 = accent2;
        this.onAccent = onAccent; this.good = good; this.warn = warn; this.bad = bad; this.cardRadiusDp = cardRadiusDp;
    }

    public static final Theme GLASS = new Theme("Glass",
            0xFF0B1020, 0xFF16224A, 0x1FFFFFFF, 0x33FFFFFF, 0xFFF4F7FF, 0xFFB9C4E4,
            0xFF5CC8FF, 0xFFFF9F45, 0xFF04101F, 0xFF6BE8A8, 0xFFFFD166, 0xFFFF9090, 28f);

    public static final Theme SPECTRUM = new Theme("Spectrum",
            0xFF1A0F3D, 0xFF0B2A5E, 0x26FFFFFF, 0x4DFFFFFF, 0xFFFFFFFF, 0xFFDDD8F7,
            0xFFFFA6D8, 0xFFFFD23F, 0xFF1B0A33, 0xFF3DF0C4, 0xFFFFC94A, 0xFFFFA3AD, 20f);

    public static Theme byName(String n) { return SPECTRUM.name.equalsIgnoreCase(n) ? SPECTRUM : GLASS; }

    public Theme other() { return this == GLASS ? SPECTRUM : GLASS; }
}
