package org.pacificlife.performance;

import java.io.File;
import java.util.Collections;
import java.util.Comparator;
import org.pacificlife.core.perf.CpuStat;
import org.pacificlife.core.perf.MemInfo;
import org.pacificlife.core.perf.SysfsReader;
import org.pacificlife.core.perf.ThermalZone;

/** Reads /proc and /sys. Keeps the previous CPU sample, because usage is a difference between two samples. */
final class Sampler {
    private CpuStat prev;

    Snapshot sample() {
        Snapshot s = new Snapshot();
        CpuStat cur = CpuStat.parse(SysfsReader.readFirstLine(new File("/proc/stat")));
        if (cur != null) {
            if (prev != null) s.cpuPercent = CpuStat.usagePercent(prev, cur);
            prev = cur;
        }
        MemInfo m = MemInfo.parse(SysfsReader.readAll(new File("/proc/meminfo")));
        if (m.usedKb() >= 0) { s.ramUsedMb = m.usedKb() / 1024; s.ramTotalMb = m.totalKb / 1024; }
        int cores = Runtime.getRuntime().availableProcessors();
        for (int i = 0; i < cores; i++) {
            String base = "/sys/devices/system/cpu/cpu" + i + "/cpufreq/";
            s.coreKhz.add(SysfsReader.readLong(new File(base + "scaling_cur_freq")));
            Long max = SysfsReader.readLong(new File(base + "cpuinfo_max_freq"));
            s.coreMaxKhz.add(max != null ? max : SysfsReader.readLong(new File(base + "scaling_max_freq")));
        }
        s.gpuHz = SysfsReader.readLong(new File("/sys/class/kgsl/kgsl-3d0/gpuclk"));
        for (ThermalZone z : ThermalZone.readAll(new File("/sys/class/thermal"))) if (!Double.isNaN(z.celsius)) s.zones.add(z);
        Collections.sort(s.zones, new Comparator<ThermalZone>() {
            @Override public int compare(ThermalZone a, ThermalZone b) { return Double.compare(b.celsius, a.celsius); }
        });
        return s;
    }
}
