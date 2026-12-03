package org.pacificlife.core.apk;

import static org.junit.Assert.*;

import java.io.File;
import java.nio.file.Files;
import org.junit.Test;

public class VerifierTest {
    private static final String ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    private static File file(String content) throws Exception {
        File f = File.createTempFile("verifier-test", ".apk");
        Files.write(f.toPath(), content.getBytes("US-ASCII"));
        f.deleteOnExit();
        return f;
    }

    @Test public void goodFilePasses() throws Exception {
        assertEquals(ApkVerifier.Result.OK, ApkVerifier.verify(file("abc"), ABC, 3));
    }
    @Test public void uppercaseAndColonsAreAccepted() throws Exception {
        String colons = ABC.toUpperCase().replaceAll("(..)(?!$)", "$1:");
        assertEquals(ApkVerifier.Result.OK, ApkVerifier.verify(file("abc"), colons, 3));
    }
    @Test public void oneChangedByteFailsTheHash() throws Exception {
        assertEquals(ApkVerifier.Result.HASH_MISMATCH, ApkVerifier.verify(file("abd"), ABC, 3));
    }
    @Test public void wrongSizeFailsBeforeHashing() throws Exception {
        assertEquals(ApkVerifier.Result.SIZE_MISMATCH, ApkVerifier.verify(file("abc"), ABC, 4));
    }
    @Test public void aMalformedExpectedHashIsRefusedNotTreatedAsMatch() throws Exception {
        for (String bad : new String[]{null, "", "abc", ABC.substring(1), ABC + "0", "zz" + ABC.substring(2)})
            assertEquals(String.valueOf(bad), ApkVerifier.Result.BAD_EXPECTED_HASH, ApkVerifier.verify(file("abc"), bad, 3));
    }
    @Test public void missingFileIsUnreadable() {
        assertEquals(ApkVerifier.Result.UNREADABLE, ApkVerifier.verify(new File("does-not-exist.apk"), ABC, 3));
    }
    @Test public void signerVerdicts() {
        String a = Fingerprint.sha256Hex("cert-a".getBytes()), b = Fingerprint.sha256Hex("cert-b".getBytes());
        assertEquals(ApkVerifier.SignerVerdict.NOT_INSTALLED, ApkVerifier.compareSigners(null, a));
        assertEquals(ApkVerifier.SignerVerdict.SAME_SIGNER, ApkVerifier.compareSigners(a, a.toUpperCase()));
        assertEquals(ApkVerifier.SignerVerdict.DIFFERENT_SIGNER, ApkVerifier.compareSigners(a, b));
        assertEquals(ApkVerifier.SignerVerdict.UNKNOWN, ApkVerifier.compareSigners(a, null));
        assertEquals(ApkVerifier.SignerVerdict.UNKNOWN, ApkVerifier.compareSigners(a, "not-a-hash"));
    }
    @Test public void fingerprintOfKnownInput() {
        assertEquals(ABC, Fingerprint.sha256Hex("abc".getBytes()));
        assertFalse(Fingerprint.same(ABC, null));
        assertFalse(Fingerprint.same("nope", "nope"));
    }
}
