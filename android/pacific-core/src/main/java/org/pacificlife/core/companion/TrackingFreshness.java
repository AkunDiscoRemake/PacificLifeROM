package org.pacificlife.core.companion;

/**
 * Decides whether phone-provided tracking data may be used right now. The headset ALWAYS keeps its native 3DoF tracking
 * (VrApi); companion data is an optional extra. When data is missing or stale the consumer must behave as if no
 * companion exists: that is how a dropped phone cannot degrade the headset.
 */
public final class TrackingFreshness {
    public enum State { NEVER, FRESH, STALE }

    private final long staleAfterMs;
    private long lastMs = Long.MIN_VALUE;

    public TrackingFreshness(long staleAfterMs) {
        if (staleAfterMs < 1) throw new IllegalArgumentException();
        this.staleAfterMs = staleAfterMs;
    }

    public synchronized void onFrame(long nowMs) { lastMs = nowMs; }

    public synchronized State state(long nowMs) {
        if (lastMs == Long.MIN_VALUE) return State.NEVER;
        return nowMs - lastMs <= staleAfterMs ? State.FRESH : State.STALE;
    }

    /** True only when companion data may be used. NEVER and STALE both mean: use native tracking alone. */
    public synchronized boolean usable(long nowMs) { return state(nowMs) == State.FRESH; }
}
