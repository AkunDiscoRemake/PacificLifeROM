package org.pacificlife.files;

import android.content.Context;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import org.pacificlife.ui.PreviewInstrumentation;
import org.pacificlife.ui.Theme;

/**
 * adb shell am instrument -w org.pacificlife.files/.FilesPreview
 * Renders the screen over a REAL scratch folder created under the app's own files dir (so sizes/dates/sorting are real).
 */
public class FilesPreview extends PreviewInstrumentation {
    private static File demo(Context c) throws Exception {
        File d = new File(c.getExternalFilesDir(null), "demo");
        if (d.exists()) FileOps.deleteTree(d);
        d.mkdirs();
        for (String n : new String[]{"Download", "Pictures", "Oculus", "Backups"}) new File(d, n).mkdir();
        String[][] files = {{"pacific-performance-debug.apk", "700000"}, {"relatorio-final-2026.pdf", "2300000"}, {"musica-ambiente.ogg", "3100000"},
                {"video-teste-360.mp4", "48000000"}, {"notas.txt", "1200"}, {"foto-01.jpg", "820000"}, {"arquivo-com-um-nome-muito-comprido-para-testar-o-corte-no-meio.zip", "5200000"}};
        for (String[] f : files) { try (FileOutputStream o = new FileOutputStream(new File(d, f[0]))) { o.write(new byte[Math.min(Integer.parseInt(f[1]), 4096)]); } }
        return d;
    }

    private static FilesState base(Context c, File d) {
        FilesState s = new FilesState();
        s.dir = d;
        s.places.add(new FilesState.Place("Armazenamento", d.getParentFile(), false));
        s.places.add(new FilesState.Place("Download", new File(d, "Download"), false));
        s.places.add(new FilesState.Place("Pictures", new File(d, "Pictures"), false));
        s.places.add(new FilesState.Place("Oculus", new File(d, "Oculus"), false));
        s.places.add(new FilesState.Place("Lixeira", new File(d, ".trash"), true));
        s.entries = Sorting.list(d, false, "", Sorting.Key.NAME, true);
        s.totalBytes = 26L * 1024 * 1024 * 1024; s.freeBytes = 9L * 1024 * 1024 * 1024;
        return s;
    }

    @Override protected List<Screen> screens() {
        List<Screen> l = new ArrayList<>();
        l.add(new Screen("files_list", new Factory() { @Override public View build(Context c, Theme t) {
            try { return FilesScreen.build(c, t, base(c, demo(c)), noop()); } catch (Exception e) { throw new RuntimeException(e); } } }));
        l.add(new Screen("files_selecting", new Factory() { @Override public View build(Context c, Theme t) {
            try { FilesState s = base(c, demo(c)); s.selecting = true; s.selected.add(s.entries.get(4)); s.selected.add(s.entries.get(6));
                s.note = "2 item(ns) para mover. Abra a pasta de destino e toque em “Colar aqui”."; return FilesScreen.build(c, t, s, noop()); } catch (Exception e) { throw new RuntimeException(e); } } }));
        l.add(new Screen("files_progress", new Factory() { @Override public View build(Context c, Theme t) {
            try { FilesState s = base(c, demo(c)); s.progressLabel = "Copiando"; s.progressPct = 62; s.key = Sorting.Key.SIZE; s.ascending = false;
                s.entries = Sorting.list(s.dir, false, "", s.key, false); return FilesScreen.build(c, t, s, noop()); } catch (Exception e) { throw new RuntimeException(e); } } }));
        l.add(new Screen("files_trash", new Factory() { @Override public View build(Context c, Theme t) {
            try { File d = demo(c); FilesState s = base(c, d); s.inTrash = true; Trash tr = new Trash(new File(d, ".trash"));
                File a = new File(d, "notas.txt"), b = new File(d, "foto-01.jpg"); tr.put(a); tr.put(b);
                s.trashEntries = tr.list(); s.selecting = true; s.selected.add(s.trashEntries.get(0).stored);
                return FilesScreen.build(c, t, s, noop()); } catch (Exception e) { throw new RuntimeException(e); } } }));
        return l;
    }

    private static FilesScreen.Handler noop() { return new FilesScreen.Handler() { @Override public void act(String a, File f, Trash.Entry e) { } }; }
}
