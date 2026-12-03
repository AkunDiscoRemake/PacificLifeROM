package org.pacificlife.core.companion;

import java.util.Random;

/**
 * Exponential backoff with jitter for reconnecting to the phone: base * 2^attempt, capped, +/- jitterFraction.
 * Call {@link #reset()} after a successful connection. Pure logic: the caller sleeps and retries.
 */
public final class ReconnectPolicy {
    private final long baseMs, maxMs;
    private final double jitter;
    private final Random random;
    private int attempt;

    public ReconnectPolicy(long baseMs, long maxMs, double jitterFraction, Random random) {
        if (baseMs < 1 || maxMs < baseMs || jitterFraction < 0 || jitterFraction >= 1) throw new IllegalArgumentException();
        this.baseMs = baseMs;
        this.maxMs = maxMs;
        this.jitter = jitterFraction;
        this.random = random;
    }

    public synchronized long nextDelayMs() {
        long raw = baseMs;
        for (int i = 0; i < attempt && raw < maxMs; i++) raw = Math.min(maxMs, raw * 2);
        attempt = Math.min(attempt + 1, 62);
        double factor = 1.0 + jitter * (random.nextDouble() * 2.0 - 1.0);
        return Math.max(1, Math.min(maxMs, Math.round(raw * factor)));
    }

    public synchronized void reset() { attempt = 0; }

    public synchronized int attempts() { return attempt; }
}
