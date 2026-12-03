package org.pacificlife.core.companion;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class CompanionTest {
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    private static byte[] key() {
        byte[] k = new byte[32];
        for (int i = 0; i < 32; i++) k[i] = (byte) (i * 7 + 1);
        return k;
    }

    // ---- PBKDF2: expected values computed with Python hashlib.pbkdf2_hmac (V1/V2 are RFC 7914 vectors) -------
    @Test public void pbkdf2Rfc7914Vector1() {
        assertEquals("55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
                hex(Pbkdf2.derive("passwd".getBytes(UTF8), "salt".getBytes(UTF8), 1, 64)));
    }
    @Test public void pbkdf2Rfc7914Vector2() {
        assertEquals("4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d",
                hex(Pbkdf2.derive("Password".getBytes(UTF8), "NaCl".getBytes(UTF8), 80000, 64)));
    }
    @Test public void pbkdf2ShortKeyVector() {
        assertEquals("7d2a5a8cfdff9cc02a6fe77a811b8ba900dd43507e87dbdf2497d456ffa0f009",
                hex(Pbkdf2.derive("12345678".getBytes(UTF8), "pacific-salt".getBytes(UTF8), 1000, 32)));
    }

    // ---- pairing -------------------------------------------------------------------------------------------------
    @Test public void bothSidesDeriveTheSameKeyAndProveIt() {
        SecureRandom r = new SecureRandom();
        String code = Pairing.newCode(r);
        assertEquals(8, code.length());
        byte[] nh = Pairing.newNonce(r), np = Pairing.newNonce(r);
        byte[] kh = Pairing.deriveKey(code, nh, np), kp = Pairing.deriveKey(code, nh, np);
        assertArrayEquals(kh, kp);
        assertTrue(Pairing.verifyProof(kh, 'P', nh, np, Pairing.proof(kp, 'P', nh, np)));
        assertTrue(Pairing.verifyProof(kp, 'H', nh, np, Pairing.proof(kh, 'H', nh, np)));
    }
    @Test public void wrongCodeFailsTheProof() {
        byte[] nh = new byte[16], np = new byte[16];
        np[0] = 9;
        byte[] good = Pairing.deriveKey("12345678", nh, np), bad = Pairing.deriveKey("12345679", nh, np);
        assertFalse(Pairing.verifyProof(good, 'P', nh, np, Pairing.proof(bad, 'P', nh, np)));
    }
    @Test public void aProofCannotBeReflectedBackWithTheOtherRole() {
        byte[] nh = new byte[16], np = new byte[16];
        byte[] k = Pairing.deriveKey("00000000", nh, np);
        // a man in the middle echoing the headset's own proof back as if it were the phone's must fail
        assertFalse(Pairing.verifyProof(k, 'P', nh, np, Pairing.proof(k, 'H', nh, np)));
    }
    @Test(expected = IllegalArgumentException.class) public void codeMustBeEightDigits() {
        Pairing.deriveKey("1234", new byte[16], new byte[16]);
    }
    @Test public void differentNoncesGiveDifferentKeys() {
        byte[] a = new byte[16], b = new byte[16];
        b[15] = 1;
        assertFalse(Arrays.equals(Pairing.deriveKey("12345678", a, a), Pairing.deriveKey("12345678", a, b)));
    }

    // ---- frames --------------------------------------------------------------------------------------------------
    @Test public void frameRoundTrip() throws Exception {
        byte[] data = Frame.encode(key(), Frame.PING, 5, "hello".getBytes(UTF8));
        Frame f = Frame.decode(key(), data, new Frame.ReplayGuard());
        assertEquals(Frame.PING, f.type);
        assertEquals(5, f.seq);
        assertEquals("hello", new String(f.payload, UTF8));
    }
    @Test public void tamperedPayloadIsRejected() {
        byte[] data = Frame.encode(key(), Frame.HAND_FRAME, 1, new byte[]{1, 2, 3, 4});
        data[Frame.HEADER + 1] ^= 0x01;
        try { Frame.decode(key(), data, new Frame.ReplayGuard()); fail(); }
        catch (FrameException e) { assertEquals(FrameException.Reason.BAD_TAG, e.reason); }
    }
    @Test public void tamperedHeaderTypeIsRejected() {
        byte[] data = Frame.encode(key(), Frame.PING, 1, new byte[0]);
        data[4] = Frame.HAND_FRAME;
        try { Frame.decode(key(), data, new Frame.ReplayGuard()); fail(); }
        catch (FrameException e) { assertEquals(FrameException.Reason.BAD_TAG, e.reason); }
    }
    @Test public void wrongKeyIsRejected() {
        byte[] other = key();
        other[0] ^= 1;
        byte[] data = Frame.encode(key(), Frame.PING, 1, new byte[0]);
        try { Frame.decode(other, data, new Frame.ReplayGuard()); fail(); }
        catch (FrameException e) { assertEquals(FrameException.Reason.BAD_TAG, e.reason); }
    }
    @Test public void replayedFrameIsRejected() throws Exception {
        Frame.ReplayGuard g = new Frame.ReplayGuard();
        byte[] data = Frame.encode(key(), Frame.PING, 7, new byte[0]);
        Frame.decode(key(), data, g);
        try { Frame.decode(key(), data, g); fail(); }
        catch (FrameException e) { assertEquals(FrameException.Reason.REPLAY, e.reason); }
    }
    @Test public void olderSequenceIsRejectedNewerAccepted() throws Exception {
        Frame.ReplayGuard g = new Frame.ReplayGuard();
        Frame.decode(key(), Frame.encode(key(), Frame.PING, 10, new byte[0]), g);
        try { Frame.decode(key(), Frame.encode(key(), Frame.PING, 9, new byte[0]), g); fail(); }
        catch (FrameException e) { assertEquals(FrameException.Reason.REPLAY, e.reason); }
        Frame.decode(key(), Frame.encode(key(), Frame.PING, 11, new byte[0]), g);
    }
    @Test public void aForgedFrameDoesNotBurnSequenceNumbers() throws Exception {
        Frame.ReplayGuard g = new Frame.ReplayGuard();
        byte[] forged = Frame.encode(new byte[32], Frame.PING, 1000, new byte[0]);   // wrong key, huge seq
        try { Frame.decode(key(), forged, g); fail(); } catch (FrameException expected) { }
        Frame.decode(key(), Frame.encode(key(), Frame.PING, 1, new byte[0]), g);     // legitimate seq 1 must still pass
    }
    @Test public void badMagicAndTruncationAreRejected() {
        byte[] data = Frame.encode(key(), Frame.PING, 1, new byte[0]);
        byte[] bad = data.clone();
        bad[0] = 'X';
        try { Frame.decode(key(), bad, new Frame.ReplayGuard()); fail(); } catch (FrameException e) { assertEquals(FrameException.Reason.BAD_MAGIC, e.reason); }
        try { Frame.decode(key(), Arrays.copyOf(data, data.length - 1), new Frame.ReplayGuard()); fail(); } catch (FrameException e) { assertEquals(FrameException.Reason.TRUNCATED, e.reason); }
    }
    @Test public void absurdLengthIsRefusedBeforeAllocating() throws Exception {
        byte[] data = Frame.encode(key(), Frame.PING, 1, new byte[0]);
        data[10] = (byte) 0x7f;   // length field = 0x7fxxxxxx: ~2 GiB
        try { Frame.readFrom(key(), new ByteArrayInputStream(data), new Frame.ReplayGuard()); fail(); }
        catch (FrameException e) { assertEquals(FrameException.Reason.TOO_LARGE, e.reason); }
    }
    @Test public void streamReadsConsecutiveFrames() throws Exception {
        byte[] a = Frame.encode(key(), Frame.PING, 1, "a".getBytes(UTF8)), b = Frame.encode(key(), Frame.PONG, 2, "bb".getBytes(UTF8));
        byte[] both = new byte[a.length + b.length];
        System.arraycopy(a, 0, both, 0, a.length);
        System.arraycopy(b, 0, both, a.length, b.length);
        ByteArrayInputStream in = new ByteArrayInputStream(both);
        Frame.ReplayGuard g = new Frame.ReplayGuard();
        assertEquals("a", new String(Frame.readFrom(key(), in, g).payload, UTF8));
        assertEquals("bb", new String(Frame.readFrom(key(), in, g).payload, UTF8));
    }

    // ---- hand frames ---------------------------------------------------------------------------------------------
    private static HandFrame.Hand hand(boolean right, float seed) {
        float[] xyz = new float[63];
        for (int i = 0; i < 63; i++) xyz[i] = seed + i * 0.001f;
        return new HandFrame.Hand(right, 0.93f, xyz);
    }
    @Test public void handFrameRoundTrip() throws Exception {
        HandFrame f = new HandFrame(123456789L, Arrays.asList(hand(false, 0.1f), hand(true, 0.5f)));
        HandFrame d = HandFrame.decode(f.encode());
        assertEquals(123456789L, d.timestampNanos);
        assertEquals(2, d.hands.size());
        assertFalse(d.hands.get(0).right);
        assertTrue(d.hands.get(1).right);
        assertArrayEquals(f.hands.get(1).xyz, d.hands.get(1).xyz, 0f);
    }
    @Test public void noHandsIsValid() throws Exception {
        assertEquals(0, HandFrame.decode(new HandFrame(1, new ArrayList<HandFrame.Hand>()).encode()).hands.size());
    }
    @Test public void malformedHandFramesAreRejected() {
        byte[] ok = new HandFrame(1, Arrays.asList(hand(true, 0f))).encode();
        byte[] threeHands = ok.clone();
        threeHands[8] = 3;
        byte[] nan = ok.clone();
        nan[9 + 1 + 4] = (byte) 0x7f; nan[9 + 1 + 4 + 1] = (byte) 0xc0;   // first landmark x = NaN
        byte[][] bad = {threeHands, Arrays.copyOf(ok, ok.length - 1), new byte[3], nan};
        for (byte[] b : bad) {
            try { HandFrame.decode(b); fail("accepted malformed frame"); }
            catch (FrameException e) { assertEquals(FrameException.Reason.BAD_PAYLOAD, e.reason); }
        }
    }
    @Test public void aHandFrameFitsInsideOneProtocolFrame() throws Exception {
        byte[] payload = new HandFrame(1, Arrays.asList(hand(false, 0), hand(true, 1))).encode();
        assertTrue(payload.length < Frame.MAX_PAYLOAD);
        Frame f = Frame.decode(key(), Frame.encode(key(), Frame.HAND_FRAME, 1, payload), new Frame.ReplayGuard());
        assertEquals(2, HandFrame.decode(f.payload).hands.size());
    }

    // ---- reconnect ---------------------------------------------------------------------------------------------
    @Test public void backoffGrowsIsCappedAndResets() {
        ReconnectPolicy p = new ReconnectPolicy(500, 15000, 0.0, new Random(1));   // no jitter: exact values
        assertEquals(500, p.nextDelayMs());
        assertEquals(1000, p.nextDelayMs());
        assertEquals(2000, p.nextDelayMs());
        for (int i = 0; i < 20; i++) p.nextDelayMs();
        assertEquals(15000, p.nextDelayMs());
        p.reset();
        assertEquals(500, p.nextDelayMs());
    }
    @Test public void jitterStaysInsideItsBand() {
        ReconnectPolicy p = new ReconnectPolicy(1000, 60000, 0.2, new Random(42));
        for (int i = 0; i < 200; i++) {
            long d = p.nextDelayMs();
            assertTrue("delay " + d, d >= 1 && d <= 60000);
        }
    }

    // ---- fall back to native tracking ----------------------------------------------------------------------------
    @Test public void staleOrMissingDataMeansUseNativeTrackingOnly() {
        TrackingFreshness t = new TrackingFreshness(250);
        assertEquals(TrackingFreshness.State.NEVER, t.state(0));
        assertFalse(t.usable(0));
        t.onFrame(1000);
        assertTrue(t.usable(1100));
        assertTrue(t.usable(1250));
        assertFalse("251 ms old is stale", t.usable(1251));
        assertEquals(TrackingFreshness.State.STALE, t.state(5000));   // phone disconnected
        t.onFrame(5000);                                              // phone came back
        assertTrue(t.usable(5001));
    }

    // ---- clock sync -----------------------------------------------------------------------------------------------
    @Test public void clockSyncRecoversAKnownOffsetWithSymmetricDelay() {
        ClockSync c = new ClockSync();
        long offset = 7_000_000_000L;     // phone clock is 7 s ahead
        long t0 = 1_000_000_000L, oneWay = 5_000_000L;
        c.addSample(t0, t0 + oneWay + offset, t0 + oneWay + offset + 1_000_000L, t0 + 2 * oneWay + 1_000_000L);
        assertEquals(offset, c.offset());
        assertEquals(oneWay, c.maxErrorNanos());   // rtt/2
        assertEquals(t0, c.phoneToHeadset(t0 + offset));
    }
    @Test public void clockSyncKeepsTheSampleWithTheSmallestRoundTrip() {
        ClockSync c = new ClockSync();
        long offset = 1_000_000_000L;
        // noisy sample: 40 ms one way out, 2 ms back (asymmetric) -> biased offset, large rtt
        c.addSample(0, 40_000_000L + offset, 40_000_000L + offset, 42_000_000L);
        long biased = c.offset();
        // clean sample: 3 ms each way
        c.addSample(100_000_000L, 103_000_000L + offset, 103_000_000L + offset, 106_000_000L);
        assertEquals(offset, c.offset());
        assertTrue("the clean sample must replace the biased one", Math.abs(c.offset() - offset) < Math.abs(biased - offset));
        assertEquals(3_000_000L, c.maxErrorNanos());
    }
    @Test public void clockSyncIgnoresImpossibleSamples() {
        ClockSync c = new ClockSync();
        c.addSample(100, 50, 50, 10);   // t3 < t0 : clock went backwards
        assertFalse(c.hasEstimate());
    }
}
