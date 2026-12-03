package org.pacificlife.core.apk;

import static org.junit.Assert.*;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import org.junit.Test;

public class ApkTest {
    private static final List<String> GO = Arrays.asList("arm64-v8a", "armeabi-v7a", "armeabi");
    @Test public void modernAppNeedsNewerAndroid() {
        ApkCompatibility.Result r = ApkCompatibility.evaluate(29, 34, Collections.<String>emptyList(), 25, GO);
        assertEquals(ApkCompatibility.Level.INCOMPATIBLE, r.level);
    }
    @Test public void wrongAbiIsIncompatible() {
        assertEquals(ApkCompatibility.Level.INCOMPATIBLE,
            ApkCompatibility.evaluate(21, 25, Arrays.asList("x86_64"), 25, GO).level);
    }
    @Test public void higherTargetOnlyWarns() {
        assertEquals(ApkCompatibility.Level.WARNING,
            ApkCompatibility.evaluate(21, 33, Arrays.asList("arm64-v8a"), 25, GO).level);
    }
    @Test public void plainJavaAppIsCompatible() {
        assertEquals(ApkCompatibility.Level.COMPATIBLE,
            ApkCompatibility.evaluate(19, 25, Collections.<String>emptyList(), 25, GO).level);
    }
    @Test public void sha256KnownVector() throws Exception {
        File f = File.createTempFile("hash-test", ".bin");
        Files.write(f.toPath(), "abc".getBytes("US-ASCII"));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Hashing.sha256(f));
        f.delete();
    }
}
