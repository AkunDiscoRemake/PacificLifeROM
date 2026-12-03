package org.pacificlife.core.apk;

import java.io.File;
import java.io.IOException;

/**
 * Checks a downloaded file against the metadata the store gave for it. The download itself is untrusted: only the
 * SHA-256 published by the store (and, separately, the signer fingerprint) decide whether it may be installed.
 */
public final class ApkVerifier {
    public enum Result { OK, UNREADABLE, SIZE_MISMATCH, HASH_MISMATCH, BAD_EXPECTED_HASH }

    private ApkVerifier() {}

    public static Result verify(File apk, String expectedSha256, long expectedSize) {
        if (Fingerprint.normalize(expectedSha256) == null) return Result.BAD_EXPECTED_HASH;
        if (!apk.isFile() || !apk.canRead()) return Result.UNREADABLE;
        if (apk.length() != expectedSize) return Result.SIZE_MISMATCH;   // cheap check first, before hashing hundreds of MB
        try {
            return Fingerprint.same(Hashing.sha256(apk), expectedSha256) ? Result.OK : Result.HASH_MISMATCH;
        } catch (IOException e) {
            return Result.UNREADABLE;
        }
    }

    /** What a signer comparison means for the user. */
    public enum SignerVerdict { NOT_INSTALLED, SAME_SIGNER, DIFFERENT_SIGNER, UNKNOWN }

    /**
     * @param installedSigner SHA-256 of the signing cert of the installed package, or null if not installed
     * @param apkSigner       SHA-256 of the signing cert of the APK about to be installed, or null if unreadable
     */
    public static SignerVerdict compareSigners(String installedSigner, String apkSigner) {
        if (installedSigner == null) return SignerVerdict.NOT_INSTALLED;
        if (Fingerprint.normalize(apkSigner) == null || Fingerprint.normalize(installedSigner) == null) return SignerVerdict.UNKNOWN;
        return Fingerprint.same(installedSigner, apkSigner) ? SignerVerdict.SAME_SIGNER : SignerVerdict.DIFFERENT_SIGNER;
    }
}
