package org.pacificlife.core.perf;

/** Parsed /proc/meminfo values, in kB. A missing field stays -1. */
public final class MemInfo {
    public long totalKb = -1, freeKb = -1, availableKb = -1, cachedKb = -1;

    public static MemInfo parse(String text) {
        MemInfo m = new MemInfo();
        if (text == null) return m;
        for (String line : text.split("\n")) {
            String[] p = line.split("\\s+");
            if (p.length < 2) continue;
            long v;
            try { v = Long.parseLong(p[1]); } catch (NumberFormatException e) { continue; }
            switch (p[0]) {
                case "MemTotal:": m.totalKb = v; break;
                case "MemFree:": m.freeKb = v; break;
                case "MemAvailable:": m.availableKb = v; break;
                case "Cached:": m.cachedKb = v; break;
                default: break;
            }
        }
        return m;
    }

    /** Used = total - available; falls back to free when the kernel has no MemAvailable. */
    public long usedKb() {
        if (totalKb < 0) return -1;
        long avail = availableKb >= 0 ? availableKb : freeKb;
        return avail < 0 ? -1 : totalKb - avail;
    }
}
