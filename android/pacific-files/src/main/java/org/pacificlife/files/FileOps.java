package org.pacificlife.files;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * File operations with the rules a file manager must never break:
 *  - NEVER overwrite: a name clash gets "name (2).ext";
 *  - never copy/move a folder into itself or its own subtree;
 *  - symbolic links are never followed (copied: skipped; deleted: only the link goes);
 *  - a partial copy is removed if it fails or is cancelled, so no half-written file is left looking complete;
 *  - one failure does not stop the rest: everything is reported in {@link Result}.
 * Pure java.io: runs (and is tested) on the host JVM.
 */
public final class FileOps {
    private FileOps() {}

    public interface Progress {
        void onBytes(long done, long total);
        boolean cancelled();
        Progress NONE = new Progress() { @Override public void onBytes(long d, long t) { } @Override public boolean cancelled() { return false; } };
    }

    public static final class Result {
        public final List<File> done = new ArrayList<>();
        public final List<String> failures = new ArrayList<>();
        public boolean cancelled;
        public boolean ok() { return failures.isEmpty() && !cancelled; }
        @Override public String toString() { return done.size() + " ok, " + failures.size() + " falhas" + (cancelled ? ", cancelado" : ""); }
    }

    // ---- names ----

    /** "a.txt" -> "a (2).txt" -> "a (3).txt" until free. Folders (no extension) -> "pasta (2)". */
    public static File uniqueIn(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists() && !isSymlink(f)) return f;
        String ext = FileKind.extension(name), stem = ext.isEmpty() ? name : name.substring(0, name.length() - ext.length() - 1);
        for (int n = 2; ; n++) {
            File c = new File(dir, stem + " (" + n + ")" + (ext.isEmpty() ? "" : "." + ext));
            if (!c.exists() && !isSymlink(c)) return c;
        }
    }

    /** @return null if the name is acceptable, otherwise the reason (in Portuguese, shown to the user). */
    public static String validateName(File dir, String name) {
        if (name == null || name.trim().isEmpty()) return "O nome não pode ficar vazio.";
        if (!name.equals(name.trim())) return "O nome não pode começar nem terminar com espaço.";
        if (name.equals(".") || name.equals("..")) return "Nome inválido.";
        if (name.indexOf('/') >= 0 || name.indexOf('\0') >= 0) return "O nome não pode conter “/”.";
        if (name.getBytes().length > 255) return "Nome longo demais (máximo 255 bytes).";
        if (new File(dir, name).exists()) return "Já existe um item com esse nome.";
        return null;
    }

    public static boolean isSymlink(File f) {
        try {
            File parent = f.getParentFile();
            if (parent == null) return false;
            return !new File(parent.getCanonicalFile(), f.getName()).getPath().equals(f.getCanonicalPath());
        } catch (IOException e) { return false; }
    }

    /** true if {@code child} is {@code parent} itself or lies below it (compared canonically). */
    public static boolean isInside(File parent, File child) {
        try {
            String p = parent.getCanonicalPath(), c = child.getCanonicalPath();
            return c.equals(p) || c.startsWith(p.endsWith(File.separator) ? p : p + File.separator);   // separator: host tests run on Windows
        } catch (IOException e) { return true; }   // cannot tell: refuse
    }

    // ---- size ----

    public static long sizeOf(File f) {
        if (isSymlink(f)) return 0;
        if (!f.isDirectory()) return f.length();
        long s = 0; File[] k = f.listFiles();
        if (k != null) for (File c : k) s += sizeOf(c);
        return s;
    }

    public static int countOf(File f) {
        if (isSymlink(f) || !f.isDirectory()) return 1;
        int n = 1; File[] k = f.listFiles();
        if (k != null) for (File c : k) n += countOf(c);
        return n;
    }

    // ---- create / rename ----

    public static File mkdir(File dir, String name) throws IOException {
        String why = validateName(dir, name);
        if (why != null) throw new IOException(why);
        File f = new File(dir, name);
        if (!f.mkdir()) throw new IOException("Não foi possível criar a pasta.");
        return f;
    }

    public static File rename(File f, String newName) throws IOException {
        if (newName.equals(f.getName())) return f;
        String why = validateName(f.getParentFile(), newName);
        if (why != null) throw new IOException(why);
        File t = new File(f.getParentFile(), newName);
        if (!f.renameTo(t)) throw new IOException("O sistema recusou renomear.");
        return t;
    }

    // ---- copy / move ----

    public static Result copy(List<File> sources, File dstDir, Progress p) {
        Result r = new Result();
        long total = 0;
        for (File s : sources) total += sizeOf(s);
        long[] done = {0};
        for (File s : sources) {
            if (p.cancelled()) { r.cancelled = true; break; }
            try { r.done.add(copyOne(s, dstDir, done, total, p, r)); }
            catch (IOException e) { r.failures.add(s.getName() + ": " + e.getMessage()); }
        }
        return r;
    }

    private static File copyOne(File s, File dstDir, long[] done, long total, Progress p, Result r) throws IOException {
        if (isSymlink(s)) throw new IOException("link simbólico ignorado");
        if (s.isDirectory() && isInside(s, dstDir)) throw new IOException("não é possível copiar uma pasta para dentro dela mesma");
        File t = uniqueIn(dstDir, s.getName());
        if (s.isDirectory()) {
            if (!t.mkdir()) throw new IOException("não foi possível criar " + t.getName());
            File[] k = s.listFiles();
            if (k != null) for (File c : k) {
                if (p.cancelled()) { r.cancelled = true; break; }
                try { copyOne(c, t, done, total, p, r); } catch (IOException e) { r.failures.add(c.getName() + ": " + e.getMessage()); }
            }
            return t;
        }
        copyFile(s, t, done, total, p);
        return t;
    }

    private static void copyFile(File s, File t, long[] done, long total, Progress p) throws IOException {
        boolean ok = false;
        try (InputStream in = new FileInputStream(s); OutputStream out = new FileOutputStream(t)) {
            byte[] buf = new byte[256 * 1024]; int n;
            while ((n = in.read(buf)) > 0) {
                if (p.cancelled()) throw new IOException("cancelado");
                out.write(buf, 0, n);
                done[0] += n; p.onBytes(done[0], total);
            }
            ok = true;
        } finally {
            if (!ok) t.delete();                           // never leave a truncated copy that looks complete
            else t.setLastModified(s.lastModified());
        }
        if (t.length() != s.length()) { t.delete(); throw new IOException("tamanho final diferente do original"); }
    }

    /** Rename when possible (same volume, instant and atomic), otherwise copy and delete the source only after a clean copy. */
    public static Result move(List<File> sources, File dstDir, Progress p) {
        Result r = new Result();
        for (File s : sources) {
            if (p.cancelled()) { r.cancelled = true; break; }
            try {
                if (s.isDirectory() && isInside(s, dstDir)) throw new IOException("não é possível mover uma pasta para dentro dela mesma");
                if (s.getParentFile() != null && isSameDir(s.getParentFile(), dstDir)) { r.done.add(s); continue; }   // already there
                File t = uniqueIn(dstDir, s.getName());
                if (s.renameTo(t)) { r.done.add(t); continue; }
                Result c = copy(java.util.Collections.singletonList(s), dstDir, p);
                if (!c.ok()) { r.failures.addAll(c.failures); if (c.cancelled) r.cancelled = true; continue; }   // keep the source
                deleteTree(s);
                r.done.addAll(c.done);
            } catch (IOException e) { r.failures.add(s.getName() + ": " + e.getMessage()); }
        }
        return r;
    }

    private static boolean isSameDir(File a, File b) {
        try { return a.getCanonicalPath().equals(b.getCanonicalPath()); } catch (IOException e) { return false; }
    }

    // ---- delete ----

    /** Permanent delete. Symlinks: only the link is removed. Refuses a filesystem root. */
    public static void deleteTree(File f) throws IOException {
        if (f.getParentFile() == null) throw new IOException("recusado: raiz do sistema de arquivos");
        if (!isSymlink(f) && f.isDirectory()) {
            File[] k = f.listFiles();
            if (k != null) for (File c : k) deleteTree(c);
        }
        if (!f.delete() && (f.exists() || isSymlink(f))) throw new IOException("não foi possível apagar " + f.getName());
    }
}
