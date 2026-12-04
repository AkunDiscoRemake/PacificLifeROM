package org.pacificlife.files;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FilesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File file(File dir, String name, String content) throws IOException {
        File f = new File(dir, name);
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(content.getBytes()); }
        return f;
    }

    // ---- names ----
    @Test public void uniqueNameKeepsExtensionAndCounts() throws Exception {
        File d = tmp.newFolder();
        file(d, "a.txt", "x");
        assertEquals("a (2).txt", FileOps.uniqueIn(d, "a.txt").getName());
        file(d, "a (2).txt", "x");
        assertEquals("a (3).txt", FileOps.uniqueIn(d, "a.txt").getName());
        new File(d, "pasta").mkdir();
        assertEquals("pasta (2)", FileOps.uniqueIn(d, "pasta").getName());
        assertEquals("novo.bin", FileOps.uniqueIn(d, "novo.bin").getName());
    }

    @Test public void validateNameRejectsBadNames() throws Exception {
        File d = tmp.newFolder(); file(d, "ja.txt", "x");
        assertNotNull(FileOps.validateName(d, ""));
        assertNotNull(FileOps.validateName(d, "  "));
        assertNotNull(FileOps.validateName(d, " a"));
        assertNotNull(FileOps.validateName(d, ".."));
        assertNotNull(FileOps.validateName(d, "a/b"));
        assertNotNull(FileOps.validateName(d, "ja.txt"));
        assertNull(FileOps.validateName(d, "ok.txt"));
    }

    // ---- copy ----
    @Test public void copyIsRecursiveAndKeepsContent() throws Exception {
        File src = tmp.newFolder(), dst = tmp.newFolder();
        File tree = new File(src, "t"); tree.mkdir();
        file(tree, "a.txt", "hello"); new File(tree, "sub").mkdir(); file(new File(tree, "sub"), "b.txt", "world!");
        FileOps.Result r = FileOps.copy(Collections.singletonList(tree), dst, FileOps.Progress.NONE);
        assertTrue(r.toString(), r.ok());
        assertEquals(11, FileOps.sizeOf(new File(dst, "t")));
        assertEquals(3, FileOps.countOf(new File(dst, "t")) - 1);     // t + a.txt + sub + b.txt = 4 nodes
        assertTrue(tree.exists());                                    // copy leaves the source
    }

    @Test public void copyNeverOverwrites() throws Exception {
        File src = tmp.newFolder(), dst = tmp.newFolder();
        File s = file(src, "a.txt", "NEW"); file(dst, "a.txt", "OLD");
        FileOps.Result r = FileOps.copy(Collections.singletonList(s), dst, FileOps.Progress.NONE);
        assertTrue(r.ok());
        assertEquals(3, new File(dst, "a.txt").length());
        assertTrue(new File(dst, "a (2).txt").exists());
        assertEquals("OLD", new String(java.nio.file.Files.readAllBytes(new File(dst, "a.txt").toPath())));
    }

    @Test public void cannotCopyFolderIntoItself() throws Exception {
        File d = tmp.newFolder(); File sub = new File(d, "sub"); sub.mkdir();
        FileOps.Result r = FileOps.copy(Collections.singletonList(d), sub, FileOps.Progress.NONE);
        assertFalse(r.ok());
        assertEquals(1, d.listFiles().length);                        // nothing was created
    }

    @Test public void cancelledCopyLeavesNoPartialFile() throws Exception {
        File src = tmp.newFolder(), dst = tmp.newFolder();
        File big = new File(src, "big.bin");
        try (FileOutputStream o = new FileOutputStream(big)) { o.write(new byte[1024 * 1024]); }
        FileOps.Progress cancelAfterFirst = new FileOps.Progress() {
            int calls;
            @Override public void onBytes(long d, long t) { calls++; }
            @Override public boolean cancelled() { return calls > 0; }
        };
        FileOps.Result r = FileOps.copy(Collections.singletonList(big), dst, cancelAfterFirst);
        assertFalse(r.ok());
        assertEquals(0, dst.listFiles().length);
    }

    // ---- move ----
    @Test public void moveRelocatesAndKeepsNames() throws Exception {
        File a = tmp.newFolder(), b = tmp.newFolder();
        File s = file(a, "m.txt", "data"); file(b, "m.txt", "other");
        FileOps.Result r = FileOps.move(Collections.singletonList(s), b, FileOps.Progress.NONE);
        assertTrue(r.ok());
        assertFalse(s.exists());
        assertEquals(2, b.listFiles().length);
    }

    @Test public void moveToSameFolderIsNoop() throws Exception {
        File a = tmp.newFolder(); File s = file(a, "m.txt", "data");
        FileOps.Result r = FileOps.move(Collections.singletonList(s), a, FileOps.Progress.NONE);
        assertTrue(r.ok());
        assertEquals(1, a.listFiles().length);
    }

    @Test public void cannotMoveFolderIntoItsOwnSubtree() throws Exception {
        File d = tmp.newFolder(); File sub = new File(d, "x"); sub.mkdir();
        FileOps.Result r = FileOps.move(Collections.singletonList(d), sub, FileOps.Progress.NONE);
        assertFalse(r.ok());
        assertTrue(d.exists() && sub.exists());
    }

    // ---- rename / mkdir ----
    @Test public void renameAndMkdirValidate() throws Exception {
        File d = tmp.newFolder(); File f = file(d, "old.txt", "x"); file(d, "taken.txt", "y");
        assertEquals("new.txt", FileOps.rename(f, "new.txt").getName());
        try { FileOps.rename(new File(d, "new.txt"), "taken.txt"); fail(); } catch (IOException expected) { }
        assertTrue(FileOps.mkdir(d, "nova").isDirectory());
        try { FileOps.mkdir(d, "nova"); fail(); } catch (IOException expected) { }
    }

    // ---- delete / trash ----
    @Test public void deleteTreeRemovesEverythingButRefusesRoot() throws Exception {
        File d = tmp.newFolder(); File t = new File(d, "t"); t.mkdir(); file(t, "a", "1"); new File(t, "s").mkdir();
        FileOps.deleteTree(t);
        assertFalse(t.exists());
        try { FileOps.deleteTree(new File("/")); fail(); } catch (IOException expected) { }
    }

    @Test public void trashRoundTrip() throws Exception {
        File d = tmp.newFolder(); File trashDir = new File(tmp.newFolder(), ".trash");
        Trash trash = new Trash(trashDir);
        File f = file(d, "doc.txt", "precious");
        trash.put(f);
        assertFalse(f.exists());
        List<Trash.Entry> es = trash.list();
        assertEquals(1, es.size());
        assertEquals(f.getAbsoluteFile(), es.get(0).original);
        file(d, "doc.txt", "new one");                                // the spot is taken meanwhile
        File back = trash.restore(es.get(0));
        assertEquals("doc (2).txt", back.getName());
        assertEquals("precious", new String(java.nio.file.Files.readAllBytes(back.toPath())));
        assertEquals(0, trash.list().size());
    }

    @Test public void trashKeepsSameNamesApartAndEmpties() throws Exception {
        File d = tmp.newFolder(); Trash trash = new Trash(new File(tmp.newFolder(), ".trash"));
        trash.put(file(d, "x.txt", "1")); trash.put(file(d, "x.txt", "2"));
        assertEquals(2, trash.list().size());
        assertTrue(trash.empty().ok());
        assertEquals(0, trash.list().size());
    }

    @Test public void trashRefusesItself() throws Exception {
        File d = tmp.newFolder(); Trash trash = new Trash(new File(d, ".trash")); new File(d, ".trash").mkdir();
        try { trash.put(d); fail(); } catch (IOException expected) { }
    }

    // ---- sorting / kinds / format ----
    @Test public void foldersFirstAndNaturalOrder() throws Exception {
        File d = tmp.newFolder();
        file(d, "file10.txt", "x"); file(d, "file2.txt", "x"); file(d, "File1.txt", "x"); new File(d, "zdir").mkdir();
        List<String> n = names(Sorting.list(d, true, "", Sorting.Key.NAME, true));
        assertEquals(Arrays.asList("zdir", "File1.txt", "file2.txt", "file10.txt"), n);
        n = names(Sorting.list(d, true, "", Sorting.Key.NAME, false));
        assertEquals("zdir", n.get(0));                               // folders stay first when descending
        assertEquals("file10.txt", n.get(1));
    }

    @Test public void sortBySizeAndHiddenAndQuery() throws Exception {
        File d = tmp.newFolder();
        file(d, "small.txt", "1"); file(d, "big.txt", "1234567"); file(d, ".hidden", "x");
        assertEquals(Arrays.asList("small.txt", "big.txt"), names(Sorting.list(d, false, "", Sorting.Key.SIZE, true)));
        assertEquals(3, Sorting.list(d, true, "", Sorting.Key.NAME, true).size());
        assertEquals(Arrays.asList("big.txt"), names(Sorting.list(d, false, "BIG", Sorting.Key.NAME, true)));
    }

    @Test public void naturalCompare() {
        assertTrue(Sorting.naturalCompare("a2", "a10") < 0);
        assertEquals(0, Sorting.naturalCompare("a02", "a2"));          // leading zeros do not matter
        assertTrue(Sorting.naturalCompare("b", "A") > 0);
    }

    @Test public void kindsAndFormat() {
        assertEquals(FileKind.APK, FileKind.ofName("X.APK"));
        assertEquals(FileKind.IMAGE, FileKind.ofName("a.JPG"));
        assertEquals(FileKind.OTHER, FileKind.ofName(".bashrc"));     // a leading dot is not an extension
        assertEquals("image/png", FileKind.exactMime("a.png"));
        assertEquals("0 B", Format.size(0));
        assertEquals("1023 B", Format.size(1023));
        assertEquals("1,0 KB", Format.size(1024));
        assertEquals("1,5 MB", Format.size(1536 * 1024));
        assertEquals("—", Format.size(-1));
    }

    private static List<String> names(List<File> fs) { List<String> o = new ArrayList<>(); for (File f : fs) o.add(f.getName()); return o; }
}
