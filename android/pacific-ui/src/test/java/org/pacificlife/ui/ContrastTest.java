package org.pacificlife.ui;

import static org.junit.Assert.*;
import org.junit.Test;

public class ContrastTest {
    private static final double TEXT = 4.5, LARGE_OR_SHAPE = 3.0;

    @Test public void knownValues() {
        assertEquals(21.0, Contrast.ratio(0xFFFFFFFF, 0xFF000000), 0.01);
        assertEquals(1.0, Contrast.ratio(0xFF777777, 0xFF777777), 0.001);
        assertEquals(4.48, Contrast.ratio(0xFF777777, 0xFFFFFFFF), 0.05);   // the classic #777 on white
    }
    @Test public void blendIsStraightAlphaComposite() {
        assertEquals(0xFF808080, Contrast.blend(0x80FFFFFF, 0xFF000000) | 0xFF000000, 0x010101);
        assertEquals(0xFF123456, Contrast.blend(0xFF123456, 0xFFFFFFFF));
        assertEquals(0xFFFFFFFF, Contrast.blend(0x00123456, 0xFFFFFFFF));
    }

    private static void check(Theme t) {
        for (int bg : new int[]{t.bgTop, t.bgBottom}) {
            int card = Contrast.blend(t.cardFill, bg);   // what the user actually sees under card text
            assertTrue(t.name + " primary text on page", Contrast.ratio(t.textPrimary, bg) >= TEXT);
            assertTrue(t.name + " secondary text on page", Contrast.ratio(t.textSecondary, bg) >= TEXT);
            assertTrue(t.name + " primary text on card", Contrast.ratio(t.textPrimary, card) >= TEXT);
            assertTrue(t.name + " secondary text on card", Contrast.ratio(t.textSecondary, card) >= TEXT);
            // accent as TEXT/icon colour on cards and as a shape against the page
            assertTrue(t.name + " accent on card", Contrast.ratio(t.accent, card) >= TEXT);
            assertTrue(t.name + " accent2 on card", Contrast.ratio(t.accent2, card) >= TEXT);
            for (int tone : new int[]{t.good, t.warn, t.bad}) assertTrue(t.name + " status colour on card", Contrast.ratio(tone, card) >= TEXT);
            assertTrue(t.name + " card edge is visible", Contrast.ratio(t.cardStroke, bg) >= 1.3);
        }
        // text placed ON a filled button / pill
        for (int fill : new int[]{t.accent, t.accent2, t.good, t.warn, t.bad})
            assertTrue(t.name + " onAccent on " + Integer.toHexString(fill), Contrast.ratio(t.onAccent, fill) >= TEXT);
    }
    @Test public void glassMeetsWcagAA() { check(Theme.GLASS); }
    @Test public void spectrumMeetsWcagAA() { check(Theme.SPECTRUM); }
    @Test public void gradientsAreOpaque() {
        for (Theme t : new Theme[]{Theme.GLASS, Theme.SPECTRUM}) {
            assertEquals(0xFF, t.bgTop >>> 24);
            assertEquals(0xFF, t.bgBottom >>> 24);
        }
    }
    @Test public void themeLookupAndToggle() {
        assertSame(Theme.GLASS, Theme.byName("glass"));
        assertSame(Theme.SPECTRUM, Theme.byName("SPECTRUM"));
        assertSame(Theme.GLASS, Theme.byName("whatever"));
        assertSame(Theme.SPECTRUM, Theme.GLASS.other());
        assertSame(Theme.GLASS, Theme.SPECTRUM.other());
    }
}
