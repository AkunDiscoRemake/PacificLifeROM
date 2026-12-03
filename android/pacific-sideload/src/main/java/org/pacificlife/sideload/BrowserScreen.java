package org.pacificlife.sideload;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import org.pacificlife.ui.Icons;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.Ui;
import org.pacificlife.ui.Ui.Style;
import org.pacificlife.ui.Ui.Tone;

/** File explorer (folders and APKs only) and the install history list. Pure builders shared with the preview renderer. */
final class BrowserScreen {
    private BrowserScreen() {}

    static final class Entry {
        final String name; final boolean dir; final View.OnClickListener onClick;
        Entry(String name, boolean dir, View.OnClickListener onClick) { this.name = name; this.dir = dir; this.onClick = onClick; }
    }

    private static View titleBar(Context c, Theme t, Drawable ic, String title, String subtitle, View... trailing) {
        LinearLayout box = new LinearLayout(c);
        box.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout actions = new LinearLayout(c);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        for (View v : trailing) actions.addView(v, Ui.lp(c, -2, -2, 10, 0, 0, 0));
        box.addView(Ui.header(c, t, ic, title, subtitle, actions), new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    static View files(Context c, Theme t, String path, String note, List<Entry> entries, View.OnClickListener onUp,
                      View.OnClickListener onHistory, View.OnClickListener onTheme) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.page(t));
        int pad = Ui.dp(c, 24);
        root.setPadding(pad, Ui.dp(c, 18), pad, Ui.dp(c, 16));
        root.addView(titleBar(c, t, Icons.apk(t.accent), "Pacific Sideload", path,
                Ui.button(c, t, "Histórico", false, onHistory), Ui.button(c, t, "Tema: " + t.name, false, onTheme)));

        LinearLayout card = Ui.card(c, t);
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(Ui.pill(c, t, entries.size() + " itens", Tone.NEUTRAL));
        if (note != null) bar.addView(Ui.text(c, t, note, Style.CAPTION), Ui.lp(c, -2, -2, 12, 0, 0, 0));
        View spacer = new View(c);
        bar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        if (onUp != null) bar.addView(Ui.button(c, t, "↑  Subir", false, onUp));
        card.addView(bar);

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        for (Entry e : entries) list.addView(row(c, t, e), Ui.lp(c, -1, -2, 0, 8, 0, 0));
        if (entries.isEmpty()) list.addView(Ui.text(c, t, "Nenhuma pasta ou APK aqui. Copie APKs para esta pasta e volte.", Style.BODY), Ui.lp(c, -2, -2, 0, 24, 0, 0));
        ScrollView sv = new ScrollView(c);
        sv.addView(list);
        card.addView(sv, Ui.lp(c, -1, 0, 0, 6, 0, 0).weightOf(1f));
        root.addView(card, Ui.lp(c, -1, 0, 0, 12, 0, 0).weightOf(1f));
        return root;
    }

    private static View row(Context c, Theme t, Entry e) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(c, 60));
        r.setPadding(Ui.dp(c, 14), Ui.dp(c, 8), Ui.dp(c, 14), Ui.dp(c, 8));
        r.setBackground(Ui.glass(c, t, 16));
        r.addView(Ui.icon(c, e.dir ? Icons.folder(t.accent2) : Icons.apk(t.accent), 30));
        TextView name = Ui.text(c, t, e.name, Style.BODY);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        r.addView(name, Ui.lp(c, 0, -2, 14, 0, 12, 0).weightOf(1f));
        r.addView(Ui.pill(c, t, e.dir ? "pasta" : "APK", e.dir ? Tone.NEUTRAL : Tone.ACCENT));
        r.setClickable(true);
        if (e.onClick != null) r.setOnClickListener(e.onClick);
        return r;
    }

    static View history(Context c, Theme t, List<String> lines, View.OnClickListener onBack, View.OnClickListener onTheme) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.page(t));
        int pad = Ui.dp(c, 24);
        root.setPadding(pad, Ui.dp(c, 18), pad, Ui.dp(c, 16));
        root.addView(titleBar(c, t, Icons.history(t.accent), "Histórico de instalações", "Últimas 100, mais novas primeiro",
                Ui.button(c, t, "Voltar", false, onBack), Ui.button(c, t, "Tema: " + t.name, false, onTheme)));
        LinearLayout card = Ui.card(c, t);
        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        if (lines.isEmpty()) list.addView(Ui.text(c, t, "Nenhuma instalação registrada ainda.", Style.BODY));
        for (String l : lines) {
            boolean ok = l.contains("SUCCESS"), bad = l.contains("FAIL");
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
            r.setBackground(Ui.glass(c, t, 16));
            r.addView(Ui.icon(c, ok ? Icons.check(t.good) : bad ? Icons.warning(t.bad) : Icons.history(t.textSecondary), 26));
            TextView tv = Ui.text(c, t, l, Style.CAPTION);
            tv.setSingleLine(true);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(tv, Ui.lp(c, 0, -2, 12, 0, 0, 0).weightOf(1f));
            list.addView(r, Ui.lp(c, -1, -2, 0, 8, 0, 0));
        }
        ScrollView sv = new ScrollView(c);
        sv.addView(list);
        card.addView(sv, new LinearLayout.LayoutParams(-1, -1));
        root.addView(card, Ui.lp(c, -1, 0, 0, 12, 0, 0).weightOf(1f));
        return root;
    }
}
