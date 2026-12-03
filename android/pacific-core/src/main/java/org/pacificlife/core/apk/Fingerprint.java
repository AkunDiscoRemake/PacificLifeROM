package org.pacificlife.core.apk;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** SHA-256 fingerprints of certificates and files, in the lower-case hex form used by the store schema. */
public final class Fingerprint {
    private Fingerprint() {}

    public static String sha256Hex(byte[] data) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Accepts "AB:CD:..", upper case, spaces; returns 64 lower-case hex chars or null if it is not a SHA-256. */
    public static String normalize(String s) {
        if (s == null) return null;
        String h = s.replaceAll("[: \t\r\n]", "").toLowerCase(Locale.ROOT);
        return h.matches("[0-9a-f]{64}") ? h : null;
    }

    /** True only if both are valid SHA-256 values and equal (constant-time over the 32 bytes). */
    public static boolean same(String a, String b) {
        String x = normalize(a), y = normalize(b);
        if (x == null || y == null) return false;
        return MessageDigest.isEqual(x.getBytes(), y.getBytes());
    }
}
