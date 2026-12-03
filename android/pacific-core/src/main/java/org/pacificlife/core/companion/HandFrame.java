package org.pacificlife.core.companion;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hand-tracking result sent by the phone (EXPERIMENTAL). One frame = up to two hands, 21 landmarks each (the layout of
 * MediaPipe Hand Landmarker). Coordinates are what the phone's camera saw: x, y normalised to the CAMERA image and z a
 * relative depth. They are NOT positions in the headset's space: turning them into that needs a camera-to-headset
 * calibration that this project does not have yet. Consumers must treat them as "a hand pose in the phone's view".
 *
 * Wire layout (big-endian): int64 timestampNanos (PHONE monotonic clock) | uint8 handCount (0..2) |
 *   per hand: uint8 handedness (0 left, 1 right) | float32 score | 21 x (float32 x, y, z)
 */
public final class HandFrame {
    public static final int LANDMARKS = 21, MAX_HANDS = 2, BYTES_PER_HAND = 1 + 4 + LANDMARKS * 12;

    public static final class Hand {
        public final boolean right;
        public final float score;
        public final float[] xyz;   // 63 floats: x0,y0,z0,x1,...

        public Hand(boolean right, float score, float[] xyz) {
            if (xyz.length != LANDMARKS * 3) throw new IllegalArgumentException("need 63 floats");
            this.right = right;
            this.score = score;
            this.xyz = xyz;
        }
    }

    public final long timestampNanos;
    public final List<Hand> hands;

    public HandFrame(long timestampNanos, List<Hand> hands) {
        if (hands.size() > MAX_HANDS) throw new IllegalArgumentException("at most 2 hands");
        this.timestampNanos = timestampNanos;
        this.hands = Collections.unmodifiableList(new ArrayList<>(hands));
    }

    public byte[] encode() {
        ByteBuffer b = ByteBuffer.allocate(9 + hands.size() * BYTES_PER_HAND);
        b.putLong(timestampNanos).put((byte) hands.size());
        for (Hand h : hands) {
            b.put((byte) (h.right ? 1 : 0)).putFloat(h.score);
            for (float f : h.xyz) b.putFloat(f);
        }
        return b.array();
    }

    public static HandFrame decode(byte[] data) throws FrameException {
        if (data.length < 9) throw new FrameException(FrameException.Reason.BAD_PAYLOAD, "too short");
        ByteBuffer b = ByteBuffer.wrap(data);
        long ts = b.getLong();
        int n = b.get() & 0xFF;
        if (n > MAX_HANDS) throw new FrameException(FrameException.Reason.BAD_PAYLOAD, "hand count " + n);
        if (data.length != 9 + n * BYTES_PER_HAND) throw new FrameException(FrameException.Reason.BAD_PAYLOAD, "length mismatch");
        List<Hand> hands = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int side = b.get() & 0xFF;
            if (side > 1) throw new FrameException(FrameException.Reason.BAD_PAYLOAD, "handedness " + side);
            float score = b.getFloat();
            if (Float.isNaN(score) || score < 0f || score > 1f) throw new FrameException(FrameException.Reason.BAD_PAYLOAD, "score");
            float[] xyz = new float[LANDMARKS * 3];
            for (int k = 0; k < xyz.length; k++) {
                float f = b.getFloat();
                if (Float.isNaN(f) || Float.isInfinite(f)) throw new FrameException(FrameException.Reason.BAD_PAYLOAD, "non-finite landmark");
                xyz[k] = f;
            }
            hands.add(new Hand(side == 1, score, xyz));
        }
        return new HandFrame(ts, hands);
    }
}
