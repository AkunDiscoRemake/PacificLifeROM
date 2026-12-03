package org.pacificlife.sdksample;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.List;
import org.pacificlife.core.FeatureStatus;
import org.pacificlife.sdk.FeatureInfo;
import org.pacificlife.ui.Icons;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.Ui;
import org.pacificlife.ui.Ui.Style;
import org.pacificlife.ui.Ui.Tone;

/** One row per SDK feature: availability, honest maturity label and the evidence behind the answer. */
final class SampleScreen {
    private SampleScreen() {}

    static Tone maturityTone(FeatureStatus s) {
        switch (s) {
            case HARDWARE_TESTED: return Tone.GOOD;
            case EMULATOR_TESTED: case COMPILED: case IMPLEMENTED: return Tone.ACCENT;
            case EXPERIMENTAL: return Tone.WARN;
            default: return Tone.BAD;     // BLOCKED
        }
    }

    static View build(Context c, Theme t, List<FeatureInfo> features, String plan, View.OnClickListener onTheme) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.page(t));
        int pad = Ui.dp(c, 24);
        root.setPadding(pad, Ui.dp(c, 18), pad, Ui.dp(c, 16));
        root.addView(Ui.header(c, t, Icons.code(t.accent), "Pacific SDK", plan,
                Ui.button(c, t, "Tema: " + t.name, false, onTheme)));

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        for (FeatureInfo f : features) {
            LinearLayout card = Ui.card(c, t);
            LinearLayout top = new LinearLayout(c);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(Ui.icon(c, f.isAvailable() ? Icons.check(t.good) : Icons.warning(t.warn), 28));
            top.addView(Ui.text(c, t, f.feature.name(), Style.HEADING), Ui.lp(c, 0, -2, 12, 0, 0, 0).weightOf(1f));
            top.addView(Ui.pill(c, t, f.isAvailable() ? "DISPONÍVEL" : "INDISPONÍVEL", f.isAvailable() ? Tone.GOOD : Tone.BAD));
            top.addView(Ui.pill(c, t, f.maturity.name(), maturityTone(f.maturity)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
            card.addView(top);
            card.addView(Ui.text(c, t, f.evidence, Style.CAPTION), Ui.lp(c, -1, -2, 40, 6, 0, 0));
            list.addView(card, Ui.lp(c, -1, -2, 0, 10, 0, 0));
        }
        ScrollView sv = new ScrollView(c);
        sv.addView(list);
        root.addView(sv, Ui.lp(c, -1, 0, 0, 6, 0, 0).weightOf(1f));
        return root;
    }
}
