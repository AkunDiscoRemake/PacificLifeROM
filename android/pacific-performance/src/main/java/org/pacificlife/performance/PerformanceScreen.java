package org.pacificlife.performance;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;
import org.pacificlife.core.perf.ThermalZone;
import org.pacificlife.ui.Icons;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.Ui;
import org.pacificlife.ui.Ui.Style;
import org.pacificlife.ui.Ui.Tone;

/** Pure view builder: a Snapshot and a Theme in, a View tree out. Used by the Activity and by the preview renderer. */
final class PerformanceScreen {
    private PerformanceScreen() {}

    /** Colour bands are an illustration of "warmer", NOT limits published by the hardware vendor. */
    static Tone toneForTemp(double c) { return c < 45 ? Tone.GOOD : c < 60 ? Tone.WARN : Tone.BAD; }
    static Tone toneForLoad(double pct) { return pct < 60 ? Tone.ACCENT : pct < 85 ? Tone.WARN : Tone.BAD; }

    static View build(Context c, Theme t, Snapshot s, View.OnClickListener onTheme) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.page(t));
        int pad = Ui.dp(c, 24);
        root.setPadding(pad, Ui.dp(c, 18), pad, Ui.dp(c, 16));

        TextView themeBtn = Ui.button(c, t, "Tema: " + t.name, false, onTheme);
        root.addView(Ui.header(c, t, Icons.cpu(t.accent), "Pacific Performance",
                "Somente leitura · mostra só o que o kernel expõe, nada é estimado", themeBtn));

        LinearLayout row1 = new LinearLayout(c);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(cpuCard(c, t, s), Ui.lp(c, 0, -1, 0, 0, 10, 0).weightOf(1f));
        row1.addView(ramCard(c, t, s), Ui.lp(c, 0, -1, 10, 0, 10, 0).weightOf(1f));
        row1.addView(gpuCard(c, t, s), Ui.lp(c, 0, -1, 10, 0, 0, 0).weightOf(1f));
        root.addView(row1, Ui.lp(c, -1, 0, 0, 12, 0, 0).weightOf(1f));

        LinearLayout row2 = new LinearLayout(c);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(coresCard(c, t, s), Ui.lp(c, 0, -1, 0, 0, 10, 0).weightOf(1f));
        row2.addView(thermalCard(c, t, s), Ui.lp(c, 0, -1, 10, 0, 0, 0).weightOf(1.2f));
        root.addView(row2, Ui.lp(c, -1, 0, 0, 12, 0, 0).weightOf(1f));
        return root;
    }

    private static LinearLayout titled(Context c, Theme t, android.graphics.drawable.Drawable ic, String label) {
        LinearLayout card = Ui.card(c, t);
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.icon(c, ic, 26));
        head.addView(Ui.text(c, t, label, Style.CAPTION), Ui.lp(c, -2, -2, 10, 0, 0, 0));
        card.addView(head);
        return card;
    }

    private static View cpuCard(Context c, Theme t, Snapshot s) {
        LinearLayout card = titled(c, t, Icons.cpu(t.accent), "PROCESSADOR");
        boolean ok = s.cpuPercent >= 0;
        card.addView(Ui.colored(c, t, ok ? String.format(Locale.US, "%.0f%%", s.cpuPercent) : "medindo…", Style.METRIC, ok ? toneForLoad(s.cpuPercent) : Tone.NEUTRAL), Ui.lp(c, -2, -2, 0, 4, 0, 0));
        card.addView(Ui.bar(c, t, ok ? (float) (s.cpuPercent / 100.0) : 0f, ok ? toneForLoad(s.cpuPercent) : Tone.NEUTRAL), Ui.lp(c, -1, -2, 0, 8, 0, 0));
        long lo = Long.MAX_VALUE, hi = 0;
        for (Long k : s.coreKhz) if (k != null) { lo = Math.min(lo, k); hi = Math.max(hi, k); }
        card.addView(Ui.text(c, t, hi == 0 ? "frequências indisponíveis" : String.format(Locale.US, "%d núcleos · %d–%d MHz agora", s.coreKhz.size(), lo / 1000, hi / 1000), Style.CAPTION), Ui.lp(c, -2, -2, 0, 7, 0, 0));
        return card;
    }

    private static View ramCard(Context c, Theme t, Snapshot s) {
        LinearLayout card = titled(c, t, Icons.ram(t.accent2), "MEMÓRIA");
        boolean ok = s.ramTotalMb > 0;
        double pct = ok ? 100.0 * s.ramUsedMb / s.ramTotalMb : 0;
        card.addView(Ui.colored(c, t, ok ? String.format(Locale.US, "%.0f%%", pct) : "n/d", Style.METRIC, ok ? toneForLoad(pct) : Tone.NEUTRAL), Ui.lp(c, -2, -2, 0, 4, 0, 0));
        card.addView(Ui.bar(c, t, (float) (pct / 100.0), ok ? toneForLoad(pct) : Tone.NEUTRAL), Ui.lp(c, -1, -2, 0, 8, 0, 0));
        card.addView(Ui.text(c, t, ok ? s.ramUsedMb + " de " + s.ramTotalMb + " MB em uso" : "indisponível", Style.CAPTION), Ui.lp(c, -2, -2, 0, 7, 0, 0));
        return card;
    }

    private static View gpuCard(Context c, Theme t, Snapshot s) {
        LinearLayout card = titled(c, t, Icons.gpu(t.accent), "GPU (ADRENO)");
        boolean ok = s.gpuHz != null;
        card.addView(Ui.colored(c, t, ok ? (s.gpuHz / 1000000) + " MHz" : "n/d", Style.METRIC, ok ? Tone.ACCENT : Tone.NEUTRAL), Ui.lp(c, -2, -2, 0, 4, 0, 0));
        card.addView(Ui.pill(c, t, ok ? "clock atual lido de kgsl" : "não legível por este app", ok ? Tone.GOOD : Tone.NEUTRAL), Ui.lp(c, -2, -2, 0, 8, 0, 0));
        card.addView(Ui.text(c, t, "Uso da GPU não é exposto: não é inventado.", Style.CAPTION), Ui.lp(c, -2, -2, 0, 7, 0, 0));
        return card;
    }

    private static View coresCard(Context c, Theme t, Snapshot s) {
        LinearLayout card = titled(c, t, Icons.cpu(t.accent), "FREQUÊNCIA POR NÚCLEO");
        for (int i = 0; i < s.coreKhz.size(); i++) {
            Long k = s.coreKhz.get(i), max = s.coreMaxKhz.get(i);
            LinearLayout line = new LinearLayout(c);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(Ui.text(c, t, "cpu" + i, Style.CAPTION), new LinearLayout.LayoutParams(Ui.dp(c, 44), -2));
            float f = (k == null || max == null || max == 0) ? 0f : (float) k / max;
            line.addView(Ui.bar(c, t, f, Tone.ACCENT), Ui.lp(c, 0, Ui.dp(c, 12), 8, 0, 12, 0).weightOf(1f));
            line.addView(Ui.text(c, t, k == null ? "n/d" : (k / 1000) + " MHz", Style.CAPTION), new LinearLayout.LayoutParams(Ui.dp(c, 78), -2));
            card.addView(line, Ui.lp(c, -1, -2, 0, i == 0 ? 8 : 6, 0, 0));
        }
        return card;
    }

    private static View thermalCard(Context c, Theme t, Snapshot s) {
        LinearLayout card = titled(c, t, Icons.thermo(t.accent2), "TEMPERATURA · TOP 3");
        int shown = Math.min(3, s.zones.size());
        if (shown == 0) card.addView(Ui.text(c, t, "sensores não legíveis", Style.BODY), Ui.lp(c, -2, -2, 0, 14, 0, 0));
        for (int i = 0; i < shown; i++) {
            ThermalZone z = s.zones.get(i);
            LinearLayout line = new LinearLayout(c);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(Ui.text(c, t, z.name, Style.BODY), Ui.lp(c, 0, -2, 0, 0, 0, 0).weightOf(1f));
            line.addView(Ui.pill(c, t, String.format(Locale.US, "%.1f °C", z.celsius), toneForTemp(z.celsius)));
            card.addView(line, Ui.lp(c, -1, -2, 0, i == 0 ? 6 : 4, 0, 0));
        }
        card.addView(Ui.text(c, t, "Cores ilustrativas, não limites do fabricante.", Style.CAPTION), Ui.lp(c, -2, -2, 0, 7, 0, 0));
        return card;
    }
}
