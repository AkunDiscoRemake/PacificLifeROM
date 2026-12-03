package org.pacificlife.core.companion;

import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * PBKDF2-HMAC-SHA256 (RFC 8018). Written by hand because SecretKeyFactory "PBKDF2WithHmacSHA256" only exists from
 * Android 8 (API 26) and the Oculus Go runs API 25. Verified against vectors computed with Python's hashlib.
 */
public final class Pbkdf2 {
    private Pbkdf2() {}

    public static byte[] derive(byte[] password, byte[] salt, int iterations, int dkLen) {
        if (iterations < 1) throw new IllegalArgumentException("iterations");
        if (dkLen < 1) throw new IllegalArgumentException("dkLen");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(password.length == 0 ? new byte[1] : password, "HmacSHA256"));
            int hLen = mac.getMacLength();
            int blocks = (dkLen + hLen - 1) / hLen;
            byte[] out = new byte[dkLen];
            for (int i = 1; i <= blocks; i++) {
                mac.update(salt);
                mac.update(new byte[]{(byte) (i >>> 24), (byte) (i >>> 16), (byte) (i >>> 8), (byte) i});
                byte[] u = mac.doFinal();
                byte[] t = u.clone();
                for (int c = 1; c < iterations; c++) {
                    u = mac.doFinal(u);
                    for (int k = 0; k < t.length; k++) t[k] ^= u[k];
                }
                System.arraycopy(t, 0, out, (i - 1) * hLen, Math.min(hLen, dkLen - (i - 1) * hLen));
            }
            return out;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is mandatory on every JVM/Android", e);
        }
    }
}
