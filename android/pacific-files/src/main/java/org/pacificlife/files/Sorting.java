package org.pacificlife.files;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Listing, filtering and ordering of one folder. Folders always come first, whatever the key. */
public final class Sorting {
    private Sorting() {}
    public enum Key { NAME("Nome"), SIZE("Tamanho"), DATE("Data"), TYPE("Tipo");
        public final String label; Key(String l) { label = l; } }

    public static List<File> list(File dir, boolean showHidden, String query, Key key, boolean ascending) {
        File[] fs = dir.listFiles();
        List<File> out = new ArrayList<>();
        if (fs == null) return out;
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (File f : fs) {
            if (!showHidden && f.getName().startsWith(".")) continue;
            if (!q.isEmpty() && !f.getName().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(f);
        }
        Collections.sort(out, comparator(key, ascending));
        return out;
    }

    public static Comparator<File> comparator(final Key key, final boolean asc) {
        return new Comparator<File>() {
            @Override public int compare(File a, File b) {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;     // folders first, never flipped
                int c;
                switch (key) {
                    case SIZE: c = Long.compare(a.isDirectory() ? 0 : a.length(), b.isDirectory() ? 0 : b.length()); break;
                    case DATE: c = Long.compare(a.lastModified(), b.lastModified()); break;
                    case TYPE: c = FileKind.extension(a.getName()).compareTo(FileKind.extension(b.getName())); break;
                    default: c = 0;
                }
                if (c == 0) c = naturalCompare(a.getName(), b.getName());                    // tie-break: natural name order
                return asc ? c : -c;
            }
        };
    }

    /** Case-insensitive "natural" order: file2 before file10. */
    static int naturalCompare(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            char x = a.charAt(i), y = b.charAt(j);
            if (Character.isDigit(x) && Character.isDigit(y)) {
                int si = i, sj = j;
                while (i < a.length() && Character.isDigit(a.charAt(i))) i++;
                while (j < b.length() && Character.isDigit(b.charAt(j))) j++;
                String na = a.substring(si, i).replaceFirst("^0+(?=.)", ""), nb = b.substring(sj, j).replaceFirst("^0+(?=.)", "");
                if (na.length() != nb.length()) return na.length() - nb.length();
                int c = na.compareTo(nb);
                if (c != 0) return c;
            } else {
                int c = Character.toLowerCase(x) - Character.toLowerCase(y);
                if (c != 0) return c;
                i++; j++;
            }
        }
        return (a.length() - i) - (b.length() - j);
    }
}
