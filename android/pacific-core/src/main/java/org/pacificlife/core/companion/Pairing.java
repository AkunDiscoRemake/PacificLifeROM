package org.pacificlife.core.companion;

import java.nio.charset.Charset;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Phone <-> headset pairing by a short code shown on the headset and typed on the phone.
 *
 *   key   = PBKDF2-HMAC-SHA256(code, "PacificLife-pair-v1" | nonceHeadset | noncePhone)
 *   proof = HMAC(key, role | nonceHeadset | noncePhone)         role = 'H' (headset) or 'P' (phone)
 *
 * Each side proves it knows the code without sending it. Frames are then authenticated with {@code key}.
 *
 * HONEST LIMITS (see docs/modules/COMPANION.md):
 *  * An attacker who can RECORD the exchange on the LAN can brute-force the 8-digit code offline (10^8 candidates
 *    x PBKDF2 cost). The iteration count slows this down; it does not stop a determined attacker. Treat the code as
 *    protection against casual/accidental connections on a trusted network, not against an active eavesdropper.
 *  * Frames are authenticated but NOT encrypted: hand landmarks are visible to anyone on the LAN.
 */
public final class Pairing {
    public static final int ITERATIONS = 20000;
    public static final int CODE_DIGITS = 8;
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final byte[] LABEL = "PacificLife-pair-v1".getBytes(UTF8);

    private Pairing() {}

    public static String newCode(SecureRandom r) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODE_DIGITS; i++) sb.append(r.nextInt(10));
        return sb.toString();
    }

    public static byte[] newNonce(SecureRandom r) {
        byte[] n = new byte[16];
        r.nextBytes(n);
        return n;
    }

    public static byte[] deriveKey(String code, byte[] nonceHeadset, byte[] noncePhone) {
        if (code == null || !code.matches("[0-9]{" + CODE_DIGITS + "}")) throw new IllegalArgumentException("bad code");
        byte[] salt = new byte[LABEL.length + nonceHeadset.length + noncePhone.length];
        System.arraycopy(LABEL, 0, salt, 0, LABEL.length);
        System.arraycopy(nonceHeadset, 0, salt, LABEL.length, nonceHeadset.length);
        System.arraycopy(noncePhone, 0, salt, LABEL.length + nonceHeadset.length, noncePhone.length);
        return Pbkdf2.derive(code.getBytes(UTF8), salt, ITERATIONS, 32);
    }

    public static byte[] proof(byte[] key, char role, byte[] nonceHeadset, byte[] noncePhone) {
        if (role != 'H' && role != 'P') throw new IllegalArgumentException("role");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update((byte) role);
            mac.update(nonceHeadset);
            mac.update(noncePhone);
            return mac.doFinal();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Constant-time comparison; the peer's proof must carry the OTHER side's role. */
    public static boolean verifyProof(byte[] key, char peerRole, byte[] nonceHeadset, byte[] noncePhone, byte[] received) {
        return MessageDigest.isEqual(proof(key, peerRole, nonceHeadset, noncePhone), received);
    }
}
