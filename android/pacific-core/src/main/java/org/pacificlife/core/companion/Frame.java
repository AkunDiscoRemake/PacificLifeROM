package org.pacificlife.core.companion;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * One authenticated message on the phone <-> headset link.
 *
 *  offset  size  field
 *   0       4    magic "PLC1"
 *   4       1    type
 *   5       1    flags (0, reserved)
 *   6       4    sequence number (big-endian, must strictly increase per direction)
 *  10       4    payload length (big-endian, <= MAX_PAYLOAD, checked BEFORE allocating)
 *  14       n    payload
 *  14+n    32    HMAC-SHA256 over everything above, key = pairing key
 *
 * Authenticated, not encrypted. The sequence number defeats replay of a recorded frame.
 */
public final class Frame {
    public static final int HEADER = 14, TAG = 32, MAX_PAYLOAD = 64 * 1024;
    private static final byte[] MAGIC = {'P', 'L', 'C', '1'};

    public static final byte HELLO = 1, PAIR_PROOF = 2, PING = 3, PONG = 4, HAND_FRAME = 16, POSE_FRAME = 17;

    public final byte type;
    public final long seq;
    public final byte[] payload;

    public Frame(byte type, long seq, byte[] payload) {
        this.type = type;
        this.seq = seq;
        this.payload = payload;
    }

    /** Remembers the highest sequence number accepted so far; refuses anything not strictly greater. */
    public static final class ReplayGuard {
        private long last = -1;

        public synchronized void accept(long seq) throws FrameException {
            if (seq <= last) throw new FrameException(FrameException.Reason.REPLAY, "seq " + seq + " <= " + last);
            last = seq;
        }
    }

    public static byte[] encode(byte[] key, byte type, long seq, byte[] payload) {
        if (payload.length > MAX_PAYLOAD) throw new IllegalArgumentException("payload too large");
        if (seq < 0 || seq > 0xFFFFFFFFL) throw new IllegalArgumentException("seq out of range");
        ByteBuffer b = ByteBuffer.allocate(HEADER + payload.length + TAG);
        b.put(MAGIC).put(type).put((byte) 0).putInt((int) seq).putInt(payload.length).put(payload);
        byte[] tag = hmac(key, b.array(), 0, HEADER + payload.length);
        b.put(tag);
        return b.array();
    }

    /** Decodes ONE complete frame held in {@code data}; checks magic, size, tag, then replay (in that order). */
    public static Frame decode(byte[] key, byte[] data, ReplayGuard guard) throws FrameException {
        if (data.length < HEADER + TAG) throw new FrameException(FrameException.Reason.TRUNCATED, "shorter than a frame");
        for (int i = 0; i < 4; i++) if (data[i] != MAGIC[i]) throw new FrameException(FrameException.Reason.BAD_MAGIC, "magic");
        ByteBuffer b = ByteBuffer.wrap(data);
        b.position(4);
        byte type = b.get();
        b.get(); // flags
        long seq = b.getInt() & 0xFFFFFFFFL;
        long len = b.getInt() & 0xFFFFFFFFL;
        if (len > MAX_PAYLOAD) throw new FrameException(FrameException.Reason.TOO_LARGE, "length " + len);
        if (data.length != HEADER + len + TAG) throw new FrameException(FrameException.Reason.TRUNCATED, "length does not match buffer");
        byte[] expect = hmac(key, data, 0, HEADER + (int) len);
        byte[] got = new byte[TAG];
        System.arraycopy(data, HEADER + (int) len, got, 0, TAG);
        if (!MessageDigest.isEqual(expect, got)) throw new FrameException(FrameException.Reason.BAD_TAG, "authentication failed");
        guard.accept(seq);   // only AFTER authentication, so an attacker cannot burn sequence numbers
        byte[] payload = new byte[(int) len];
        System.arraycopy(data, HEADER, payload, 0, (int) len);
        return new Frame(type, seq, payload);
    }

    /** Reads one frame from a stream. The length field is validated before any payload buffer is allocated. */
    public static Frame readFrom(byte[] key, InputStream in, ReplayGuard guard) throws IOException, FrameException {
        DataInputStream d = new DataInputStream(in);
        byte[] header = new byte[HEADER];
        d.readFully(header);
        long len = ByteBuffer.wrap(header, 10, 4).getInt() & 0xFFFFFFFFL;
        if (len > MAX_PAYLOAD) throw new FrameException(FrameException.Reason.TOO_LARGE, "length " + len);
        byte[] all = new byte[(int) (HEADER + len + TAG)];
        System.arraycopy(header, 0, all, 0, HEADER);
        d.readFully(all, HEADER, (int) (len + TAG));
        return decode(key, all, guard);
    }

    private static byte[] hmac(byte[] key, byte[] data, int off, int len) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(data, off, len);
            return mac.doFinal();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
