package org.pacificlife.core.companion;

/**
 * Estimates the offset between the PHONE's clock and the HEADSET's clock from ping/pong exchanges (NTP-style), so that
 * a phone timestamp can be placed on the headset timeline.
 *
 *   t0 headset sends ping   t1 phone receives   t2 phone replies   t3 headset receives
 *   rtt    = (t3 - t0) - (t2 - t1)
 *   offset = ((t1 - t0) + (t2 - t3)) / 2          (phone clock - headset clock)
 *
 * The estimate is exact only if the network delay is symmetric. Asymmetric Wi-Fi delay biases it by up to rtt/2, so the
 * sample with the SMALLEST round trip is kept: it bounds that error.
 */
public final class ClockSync {
    private long bestRtt = Long.MAX_VALUE;
    private long bestOffset;
    private int samples;

    public synchronized void addSample(long t0, long t1, long t2, long t3) {
        long rtt = (t3 - t0) - (t2 - t1);
        if (rtt < 0) return;   // clocks went backwards or a bad sample: ignore
        samples++;
        if (rtt < bestRtt) {
            bestRtt = rtt;
            bestOffset = ((t1 - t0) + (t2 - t3)) / 2;
        }
    }

    public synchronized boolean hasEstimate() { return samples > 0; }

    /** phone clock minus headset clock, from the best sample. */
    public synchronized long offset() { return bestOffset; }

    /** Worst-case error of {@link #offset()}: half the best round trip. */
    public synchronized long maxErrorNanos() { return bestRtt == Long.MAX_VALUE ? Long.MAX_VALUE : bestRtt / 2; }

    public synchronized long phoneToHeadset(long phoneTime) { return phoneTime - bestOffset; }
}
