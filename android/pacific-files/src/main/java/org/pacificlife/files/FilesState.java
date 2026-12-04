package org.pacificlife.files;

import android.graphics.Bitmap;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Everything the screen shows. Plain data: the preview renderer builds one of these with sample content. */
final class FilesState {
    static final class Place {
        final String label; final File dir; final boolean trash;
        Place(String label, File dir, boolean trash) { this.label = label; this.dir = dir; this.trash = trash; }
    }

    File dir;
    boolean inTrash;
    List<Place> places = new ArrayList<>();
    List<File> entries = new ArrayList<>();
    List<Trash.Entry> trashEntries = new ArrayList<>();
    final Set<File> selected = new LinkedHashSet<>();
    boolean selecting;
    List<File> clip = new ArrayList<>();
    boolean clipCut;
    Sorting.Key key = Sorting.Key.NAME;
    boolean ascending = true;
    boolean showHidden;
    String note;                 // one line under the toolbar: errors, "listagem falhou", results of the last operation
    boolean noteIsError;
    String progressLabel;        // non-null while a copy/move runs
    int progressPct;
    long totalBytes = -1, freeBytes = -1;

    interface Thumbs { Bitmap get(File f); }
    Thumbs thumbs = new Thumbs() { @Override public Bitmap get(File f) { return null; } };
}
