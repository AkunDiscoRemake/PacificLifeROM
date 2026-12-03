package org.pacificlife.core.perf;

/**
 * Parsed first line ("cpu ...") of /proc/stat: cumulative jiffies since boot. CPU usage is
 * only meaningful as the difference between two samples, see {@link #usagePercent}.
 */
public final class CpuStat {
    public final long busy;
    public final long total;

    private CpuStat(long busy, long total) { this.busy = busy; this.total = total; }

    /** @return null when the line is not a valid aggregate cpu line. */
    public static CpuStat parse(String line) {
        if (line == null) return null;
        String[] p = line.trim().split("\\s+");
        // cpu user nice system idle iowait irq softirq [steal ...]
        if (p.length < 8 || !p[0].equals("cpu")) return null;
        try {
            long user = Long.parseLong(p[1]), nice = Long.parseLong(p[2]), sys = Long.parseLong(p[3]);
            long idle = Long.parseLong(p[4]), iowait = Long.parseLong(p[5]);
            long irq = Long.parseLong(p[6]), softirq = Long.parseLong(p[7]);
            long steal = p.length > 8 ? Long.parseLong(p[8]) : 0;
            long idleAll = idle + iowait;
            long busy = user + nice + sys + irq + softirq + steal;
            return new CpuStat(busy, busy + idleAll);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Percent busy between two samples, or -1 if there is no time delta. */
    public static double usagePercent(CpuStat prev, CpuStat cur) {
        long dt = cur.total - prev.total;
        if (dt <= 0) return -1;
        return 100.0 * (cur.busy - prev.busy) / dt;
    }
}
