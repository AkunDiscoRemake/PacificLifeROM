package org.pacificlife.files;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

/**
 * Safe delete: items are MOVED into a hidden trash folder on the same volume (instant, recoverable) together with a small
 * ".info" sidecar that remembers where they came from. Only "esvaziar" really deletes.
 */
public final class Trash {
    private final File dir;
    public Trash(File dir) { this.dir = dir; }

    public static final class Entry {
        public final File stored; public final File original; public final long when;
        Entry(File stored, File original, long when) { this.stored = stored; this.original = original; this.when = when; }
    }

    public File dir() { return dir; }

    public File put(File f) throws IOException {
        if (FileOps.isInside(f, dir) || FileOps.isInside(dir, f)) throw new IOException("a lixeira não pode conter a si mesma");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("não foi possível criar a lixeira");
        File t = FileOps.uniqueIn(dir, f.getName());
        File orig = f.getAbsoluteFile();
        if (!f.renameTo(t)) {
            FileOps.Result r = FileOps.move(Collections.singletonList(f), dir, FileOps.Progress.NONE);
            if (!r.ok() || r.done.isEmpty()) throw new IOException(r.failures.isEmpty() ? "falha ao mover para a lixeira" : r.failures.get(0));
            t = r.done.get(0);
        }
        Properties p = new Properties();
        p.setProperty("original", orig.getPath());
        p.setProperty("when", String.valueOf(System.currentTimeMillis()));
        try (FileOutputStream o = new FileOutputStream(info(t))) { p.store(o, null); }
        return t;
    }

    private File info(File stored) { return new File(dir, stored.getName() + ".info"); }

    public List<Entry> list() {
        List<Entry> out = new ArrayList<>();
        File[] k = dir.listFiles();
        if (k == null) return out;
        for (File f : k) {
            if (f.getName().endsWith(".info")) continue;
            Properties p = new Properties();
            try (FileInputStream in = new FileInputStream(info(f))) { p.load(in); } catch (IOException ignored) { }
            String o = p.getProperty("original");
            long when = 0; try { when = Long.parseLong(p.getProperty("when", "0")); } catch (NumberFormatException ignored) { }
            out.add(new Entry(f, o == null ? null : new File(o), when));
        }
        Collections.sort(out, new Comparator<Entry>() { @Override public int compare(Entry a, Entry b) { return Long.compare(b.when, a.when); } });
        return out;
    }

    /** Puts it back where it came from (a free name if that spot is taken); if the old folder is gone it is recreated. */
    public File restore(Entry e) throws IOException {
        if (e.original == null) throw new IOException("origem desconhecida");
        File parent = e.original.getParentFile();
        if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) throw new IOException("pasta de origem indisponível");
        File t = FileOps.uniqueIn(parent, e.original.getName());
        if (!e.stored.renameTo(t)) {
            FileOps.Result r = FileOps.move(Collections.singletonList(e.stored), parent, FileOps.Progress.NONE);
            if (!r.ok()) throw new IOException(r.failures.isEmpty() ? "falha ao restaurar" : r.failures.get(0));
            t = r.done.get(0);
        }
        info(e.stored).delete();
        return t;
    }

    public FileOps.Result empty() {
        FileOps.Result r = new FileOps.Result();
        File[] k = dir.listFiles();
        if (k == null) return r;
        for (File f : k) {
            try { FileOps.deleteTree(f); r.done.add(f); } catch (IOException ex) { r.failures.add(ex.getMessage()); }
        }
        return r;
    }
}
