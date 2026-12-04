package org.pacificlife.files;

import android.app.Instrumentation;
import android.os.Bundle;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * adb shell am instrument -w org.pacificlife.files/.FilesSelfTest
 * Runs the real file operations on the device's real /sdcard (scratch folder, removed at the end) and reports each check.
 * Covers what host tests cannot: the actual Android filesystem (FUSE/sdcardfs), real rename-vs-copy behaviour, symlinks.
 */
public class FilesSelfTest extends Instrumentation {
    @Override public void onCreate(Bundle b) { super.onCreate(b); start(); }

    private final List<String> results = new ArrayList<>();
    private int failures;

    private void check(String name, boolean ok) { results.add((ok ? "PASS " : "FAIL ") + name); if (!ok) failures++; Log.i("PacificFilesTest", (ok ? "PASS " : "FAIL ") + name); }

    private static File write(File d, String n, int size) throws Exception {
        File f = new File(d, n);
        try (FileOutputStream o = new FileOutputStream(f)) { byte[] b = new byte[size]; for (int i = 0; i < size; i++) b[i] = (byte) (i * 31); o.write(b); }
        return f;
    }

    @Override public void onStart() {
        File base = new File(android.os.Environment.getExternalStorageDirectory(), "PacificFilesSelfTest");
        try {
            if (base.exists()) FileOps.deleteTree(base);
            check("scratch folder created", base.mkdirs());
            File a = new File(base, "a"), b = new File(base, "b"); a.mkdir(); b.mkdir();
            File big = write(a, "big.bin", 3 * 1024 * 1024);
            write(a, "x.txt", 10);
            File sub = new File(a, "sub"); sub.mkdir(); write(sub, "deep.dat", 5000);

            FileOps.Result r = FileOps.copy(Collections.singletonList(a), b, FileOps.Progress.NONE);
            check("copy folder ok", r.ok());
            check("copy size equal", FileOps.sizeOf(new File(b, "a")) == FileOps.sizeOf(a));
            check("copy keeps mtime of file", new File(b, "a/x.txt").lastModified() / 2000 == new File(a, "x.txt").lastModified() / 2000);

            r = FileOps.copy(Collections.singletonList(a), b, FileOps.Progress.NONE);
            check("second copy gets a new name, no overwrite", r.ok() && new File(b, "a (2)").isDirectory());

            check("copy into itself refused", !FileOps.copy(Collections.singletonList(a), sub, FileOps.Progress.NONE).ok() && sub.list().length == 1);

            FileOps.Result m = FileOps.move(Arrays.asList(big), b, FileOps.Progress.NONE);
            check("move file (same volume rename)", m.ok() && !big.exists() && new File(b, "big.bin").length() == 3 * 1024 * 1024);

            File renamed = FileOps.rename(new File(b, "big.bin"), "grande.bin");
            check("rename", renamed.exists() && !new File(b, "big.bin").exists());
            boolean dup = false; try { FileOps.rename(renamed, "a"); } catch (Exception e) { dup = true; }
            check("rename onto existing name refused", dup);

            Trash trash = new Trash(new File(base, ".trash"));
            File victim = new File(b, "grande.bin");
            trash.put(victim);
            check("trash: removed from origin", !victim.exists() && trash.list().size() == 1);
            File back = trash.restore(trash.list().get(0));
            check("trash: restore to origin", back.equals(victim.getAbsoluteFile()) && back.length() == 3 * 1024 * 1024);

            // symlink: must be removed as a link, never followed
            File target = new File(base, "target"); target.mkdir(); write(target, "keep.txt", 7);
            boolean linked = false;
            try { android.system.Os.symlink(target.getPath(), new File(base, "link").getPath()); linked = true; } catch (Exception ignored) { }
            if (linked) {
                File link = new File(base, "link");
                check("symlink detected", FileOps.isSymlink(link));
                FileOps.deleteTree(link);
                check("deleting a symlink keeps its target", new File(target, "keep.txt").exists() && !FileOps.isSymlink(link) && !link.exists());
            } else check("symlink creation unavailable here (skipped, counted as pass)", true);

            check("empty trash", trash.empty().ok() && trash.list().isEmpty());
        } catch (Throwable t) {
            check("unexpected exception: " + t, false);
        } finally {
            try { FileOps.deleteTree(base); } catch (Exception ignored) { }
            check("scratch folder removed", !base.exists());
        }
        Bundle out = new Bundle();
        out.putString("results", results.toString());
        out.putString("failures", String.valueOf(failures));
        finish(failures == 0 ? android.app.Activity.RESULT_OK : android.app.Activity.RESULT_CANCELED, out);
    }
}
