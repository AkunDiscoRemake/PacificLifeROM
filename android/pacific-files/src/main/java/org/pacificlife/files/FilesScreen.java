package org.pacificlife.files;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

import org.pacificlife.ui.Icons;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.Ui;
import org.pacificlife.ui.Ui.Style;
import org.pacificlife.ui.Ui.Tone;

/** Pure view builder for the file manager (no Activity needed, so it can be rendered offscreen). */
final class FilesScreen {
    private FilesScreen() {}

    interface Handler { void act(String action, File file, Trash.Entry entry); }

    static View build(final Context c, final Theme t, final FilesState s, final Handler h) {
        LinearLayout root = new LinearLayout(c);
        root.setBackground(Ui.page(t));
        int pad = Ui.dp(c, 16);
        root.setPadding(pad, pad, pad, pad);
        root.addView(sidebar(c, t, s, h), new LinearLayout.LayoutParams(Ui.dp(c, 220), -1));
        root.addView(main(c, t, s, h), Ui.lp(c, 0, -1, 12, 0, 0, 0).weightOf(1f));
        return root;
    }

    // ------------------------------------------------------------------ sidebar

    private static View sidebar(Context c, Theme t, FilesState s, final Handler h) {
        LinearLayout card = Ui.card(c, t);
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.icon(c, Icons.folder(t.accent), 30));
        head.addView(Ui.text(c, t, "Pacific Files", Style.HEADING), Ui.lp(c, -2, -2, 10, 0, 0, 0));
        card.addView(head);

        LinearLayout places = new LinearLayout(c);
        places.setOrientation(LinearLayout.VERTICAL);
        for (final FilesState.Place p : s.places) {
            boolean here = p.trash ? s.inTrash : (!s.inTrash && s.dir != null && p.dir != null && FileOps.isInside(p.dir, s.dir) && sameBest(s, p));
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setMinimumHeight(Ui.dp(c, 44));
            r.setPadding(Ui.dp(c, 10), 0, Ui.dp(c, 10), 0);
            if (here) r.setBackground(Ui.glass(c, t, 14));
            r.addView(Ui.icon(c, p.trash ? Icons.trash(here ? t.accent : t.textSecondary) : Icons.folder(here ? t.accent : t.textSecondary), 24));
            TextView tv = here ? Ui.colored(c, t, p.label, Style.BODY, Tone.ACCENT) : Ui.text(c, t, p.label, Style.BODY);
            r.addView(tv, Ui.lp(c, -2, -2, 10, 0, 0, 0));
            r.setClickable(true);
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { h.act(p.trash ? "place_trash" : "place", p.dir, null); } });
            places.addView(r, Ui.lp(c, -1, -2, 0, 2, 0, 0));
        }
        ScrollView sv = new ScrollView(c);
        sv.addView(places);
        card.addView(sv, Ui.lp(c, -1, 0, 0, 10, 0, 0).weightOf(1f));

        if (s.totalBytes > 0 && s.freeBytes >= 0) {
            LinearLayout u = new LinearLayout(c);
            u.setOrientation(LinearLayout.VERTICAL);
            u.addView(Ui.text(c, t, "ARMAZENAMENTO", Style.CAPTION));
            float used = 1f - (float) s.freeBytes / s.totalBytes;
            u.addView(Ui.bar(c, t, used, used > 0.9f ? Tone.BAD : used > 0.75f ? Tone.WARN : Tone.ACCENT), Ui.lp(c, -1, -2, 0, 6, 0, 0));
            u.addView(Ui.text(c, t, Format.size(s.freeBytes) + " livres de " + Format.size(s.totalBytes), Style.CAPTION), Ui.lp(c, -2, -2, 0, 6, 0, 0));
            card.addView(u, Ui.lp(c, -1, -2, 0, 8, 0, 0));
        }
        card.addView(chip(c, t, "Tema: " + t.name, false, true, new View.OnClickListener() { @Override public void onClick(View v) { h.act("theme", null, null); } }),
                Ui.lp(c, -1, -2, 0, 10, 0, 0));
        return card;
    }

    /** Highlight only the most specific place (Downloads over Armazenamento). */
    private static boolean sameBest(FilesState s, FilesState.Place p) {
        int best = -1; FilesState.Place bp = null;
        for (FilesState.Place q : s.places) {
            if (q.trash || q.dir == null || !FileOps.isInside(q.dir, s.dir)) continue;
            int len = q.dir.getPath().length();
            if (len > best) { best = len; bp = q; }
        }
        return bp == p;
    }

    // ------------------------------------------------------------------ main column

    private static View main(Context c, Theme t, FilesState s, Handler h) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);

        // path row
        LinearLayout path = new LinearLayout(c);
        path.setGravity(Gravity.CENTER_VERTICAL);
        boolean canUp = !s.inTrash && s.dir != null && s.dir.getParentFile() != null;
        path.addView(chip(c, t, "↑", false, canUp, act(h, "up", null, null)), new LinearLayout.LayoutParams(Ui.dp(c, 52), Ui.dp(c, 52)));
        TextView p = Ui.text(c, t, s.inTrash ? "Lixeira" : (s.dir == null ? "" : s.dir.getAbsolutePath()), Style.BODY);
        p.setSingleLine(true);
        p.setEllipsize(TextUtils.TruncateAt.START);
        path.addView(p, Ui.lp(c, 0, -2, 12, 0, 0, 0).weightOf(1f));
        col.addView(path);

        // toolbar
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        if (!s.inTrash) {
            bar.addView(chip(c, t, s.key.label + (s.ascending ? " ▲" : " ▼"), false, true, act(h, "sort", null, null)));
            bar.addView(chip(c, t, "Ocultos: " + (s.showHidden ? "sim" : "não"), s.showHidden, true, act(h, "hidden", null, null)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
            bar.addView(chip(c, t, "+ Pasta", false, true, act(h, "mkdir", null, null)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
        } else {
            bar.addView(chip(c, t, "Esvaziar lixeira", false, !s.trashEntries.isEmpty(), act(h, "empty_trash", null, null)));
        }
        bar.addView(chip(c, t, s.selecting ? "Selecionando" : "Selecionar", s.selecting, true, act(h, "select_mode", null, null)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
        if (s.selecting) bar.addView(chip(c, t, "Todos", false, true, act(h, "select_all", null, null)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
        col.addView(bar, Ui.lp(c, -1, -2, 0, 8, 0, 0));

        if (s.note != null) col.addView(Ui.colored(c, t, s.note, Style.CAPTION, s.noteIsError ? Tone.BAD : Tone.NEUTRAL), Ui.lp(c, -1, -2, 4, 6, 0, 0));

        // list
        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        if (s.inTrash) {
            for (Trash.Entry e : s.trashEntries) list.addView(trashRow(c, t, s, e, h), Ui.lp(c, -1, -2, 0, 6, 0, 0));
            if (s.trashEntries.isEmpty()) list.addView(empty(c, t, "A lixeira está vazia."), Ui.lp(c, -1, -2, 0, 20, 0, 0));
        } else {
            for (File f : s.entries) list.addView(row(c, t, s, f, h), Ui.lp(c, -1, -2, 0, 6, 0, 0));
            if (s.entries.isEmpty()) list.addView(empty(c, t, "Esta pasta está vazia."), Ui.lp(c, -1, -2, 0, 20, 0, 0));
        }
        ScrollView sv = new ScrollView(c);
        sv.addView(list);
        col.addView(sv, Ui.lp(c, -1, 0, 0, 4, 0, 0).weightOf(1f));

        if (s.progressLabel != null) {
            LinearLayout pr = Ui.card(c, t);
            pr.addView(Ui.text(c, t, s.progressLabel + "  " + s.progressPct + "%", Style.CAPTION));
            pr.addView(Ui.bar(c, t, s.progressPct / 100f, Tone.ACCENT), Ui.lp(c, -1, -2, 0, 6, 0, 0));
            pr.addView(chip(c, t, "Cancelar", false, true, act(h, "cancel", null, null)), Ui.lp(c, -2, -2, 0, 8, 0, 0));
            col.addView(pr, Ui.lp(c, -1, -2, 0, 8, 0, 0));
        } else {
            View ab = actionBar(c, t, s, h);
            if (ab != null) col.addView(ab, Ui.lp(c, -1, -2, 0, 8, 0, 0));
        }
        return col;
    }

    private static View actionBar(Context c, Theme t, FilesState s, Handler h) {
        LinearLayout b = Ui.card(c, t);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8));
        int n = s.selected.size();
        if (s.inTrash) {
            if (!s.selecting || n == 0) return null;
            b.addView(Ui.text(c, t, n + " selecionado(s)", Style.BODY), Ui.lp(c, 0, -2, 0, 0, 8, 0).weightOf(1f));
            b.addView(chip(c, t, "Restaurar", true, true, act(h, "restore", null, null)));
            b.addView(chip(c, t, "Apagar", false, true, act(h, "purge", null, null)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
            return b;
        }
        if (s.selecting && n > 0) {
            b.addView(Ui.text(c, t, n + " selecionado(s)", Style.BODY), Ui.lp(c, 0, -2, 0, 0, 8, 0).weightOf(1f));
            b.addView(chip(c, t, "Copiar", false, true, act(h, "copy", null, null)));
            b.addView(chip(c, t, "Mover", false, true, act(h, "cut", null, null)), Ui.lp(c, -2, -2, 6, 0, 0, 0));
            b.addView(chip(c, t, "Excluir", false, true, act(h, "delete", null, null)), Ui.lp(c, -2, -2, 6, 0, 0, 0));
            if (n == 1) b.addView(chip(c, t, "Renomear", false, true, act(h, "rename", null, null)), Ui.lp(c, -2, -2, 6, 0, 0, 0));
            b.addView(chip(c, t, "Info", false, true, act(h, "info", null, null)), Ui.lp(c, -2, -2, 6, 0, 0, 0));
            return b;
        }
        if (!s.clip.isEmpty()) {
            b.addView(Ui.text(c, t, s.clip.size() + (s.clipCut ? " para mover" : " para copiar"), Style.BODY), Ui.lp(c, 0, -2, 0, 0, 8, 0).weightOf(1f));
            b.addView(chip(c, t, "Colar aqui", true, true, act(h, "paste", null, null)));
            b.addView(chip(c, t, "Limpar", false, true, act(h, "clear_clip", null, null)), Ui.lp(c, -2, -2, 8, 0, 0, 0));
            return b;
        }
        return null;
    }

    // ------------------------------------------------------------------ rows

    private static View row(Context c, Theme t, FilesState s, final File f, final Handler h) {
        boolean sel = s.selected.contains(f);
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(c, 60));
        r.setPadding(Ui.dp(c, 12), Ui.dp(c, 6), Ui.dp(c, 12), Ui.dp(c, 6));
        r.setBackground(Ui.glass(c, t, 16));
        if (sel) r.getBackground().setColorFilter(t.accent & 0x00FFFFFF | 0x33000000, android.graphics.PorterDuff.Mode.SRC_OVER);
        if (s.selecting) r.addView(Ui.icon(c, sel ? Icons.check(t.accent) : Icons.check(t.textSecondary), 26), box(c, 26, 0, 0, 10, 0));
        FileKind k = FileKind.of(f);
        Bitmap th = k == FileKind.IMAGE ? s.thumbs.get(f) : null;
        if (th != null) {
            ImageView iv = new ImageView(c);
            iv.setImageBitmap(th);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            r.addView(iv, new LinearLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40)));
        } else r.addView(Ui.icon(c, iconFor(t, k), 32));
        LinearLayout txt = new LinearLayout(c);
        txt.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.text(c, t, f.getName(), Style.BODY);
        name.setSingleLine(true); name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        txt.addView(name);
        String sub = (f.isDirectory() ? "" : Format.size(f.length()) + "  ·  ") + Format.date(f.lastModified());
        txt.addView(Ui.text(c, t, sub, Style.CAPTION), Ui.lp(c, -2, -2, 0, 2, 0, 0));
        r.addView(txt, Ui.lp(c, 0, -2, 12, 0, 8, 0).weightOf(1f));
        r.addView(Ui.pill(c, t, k.label, k == FileKind.APK ? Tone.ACCENT : Tone.NEUTRAL));
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { h.act("tap", f, null); } });
        r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { h.act("long", f, null); return true; } });
        return r;
    }

    private static View trashRow(Context c, Theme t, FilesState s, final Trash.Entry e, final Handler h) {
        boolean sel = s.selected.contains(e.stored);
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(c, 60));
        r.setPadding(Ui.dp(c, 12), Ui.dp(c, 6), Ui.dp(c, 12), Ui.dp(c, 6));
        r.setBackground(Ui.glass(c, t, 16));
        if (s.selecting) r.addView(Ui.icon(c, sel ? Icons.check(t.accent) : Icons.check(t.textSecondary), 26), box(c, 26, 0, 0, 10, 0));
        r.addView(Ui.icon(c, iconFor(t, FileKind.of(e.stored)), 32));
        LinearLayout txt = new LinearLayout(c);
        txt.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.text(c, t, e.stored.getName(), Style.BODY);
        name.setSingleLine(true); name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        txt.addView(name);
        TextView from = Ui.text(c, t, "veio de " + (e.original == null ? "?" : e.original.getParent()) + "  ·  " + Format.date(e.when), Style.CAPTION);
        from.setSingleLine(true); from.setEllipsize(TextUtils.TruncateAt.START);
        txt.addView(from, Ui.lp(c, -2, -2, 0, 2, 0, 0));
        r.addView(txt, Ui.lp(c, 0, -2, 12, 0, 0, 0).weightOf(1f));
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { h.act("trash_tap", null, e); } });
        return r;
    }

    static Drawable iconFor(Theme t, FileKind k) {
        switch (k) {
            case FOLDER: return Icons.folder(t.accent2);
            case IMAGE: return Icons.image(t.accent);
            case VIDEO: return Icons.play(t.accent);
            case AUDIO: return Icons.music(t.accent);
            case APK: return Icons.apk(t.good);
            case ARCHIVE: return Icons.archive(t.textSecondary);
            default: return Icons.file(t.textSecondary);
        }
    }

    // ------------------------------------------------------------------ bits

    /** Glyph icons have no intrinsic size, so an icon added with wrap_content would be 0x0: always give a fixed box. */
    private static LinearLayout.LayoutParams box(Context c, int sizeDp, float l, float tp, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(c, sizeDp), Ui.dp(c, sizeDp));
        p.setMargins(Ui.dp(c, l), Ui.dp(c, tp), Ui.dp(c, r), Ui.dp(c, b));
        return p;
    }

    private static View empty(Context c, Theme t, String msg) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER);
        l.addView(Ui.text(c, t, msg, Style.BODY));
        return l;
    }

    private static View.OnClickListener act(final Handler h, final String a, final File f, final Trash.Entry e) {
        return new View.OnClickListener() { @Override public void onClick(View v) { h.act(a, f, e); } };
    }

    /** Secondary control, 52 dp tall (the toolbar would not fit the 480 dp panel with 64 dp buttons). */
    static TextView chip(Context c, Theme t, String text, boolean on, boolean enabled, View.OnClickListener l) {
        TextView v = Ui.button(c, t, text, on, enabled ? l : null);
        v.setTextSize(16f);
        v.setMinHeight(Ui.dp(c, 52));
        v.setMinWidth(Ui.dp(c, 52));
        v.setPadding(Ui.dp(c, 16), Ui.dp(c, 8), Ui.dp(c, 16), Ui.dp(c, 8));
        v.setMaxLines(1);
        if (!enabled) v.setAlpha(0.4f);
        return v;
    }
}
