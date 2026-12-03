package org.pacificlife.core.perf;

import static org.junit.Assert.*;
import org.junit.Test;

public class PerfParsersTest {
    @Test public void cpuUsageBetweenSamples() {
        CpuStat a = CpuStat.parse("cpu  100 0 100 800 0 0 0 0 0 0");
        CpuStat b = CpuStat.parse("cpu  150 0 150 900 0 0 0 0 0 0");
        // busy +100, idle +100 -> 50 %
        assertEquals(50.0, CpuStat.usagePercent(a, b), 0.001);
    }
    @Test public void cpuRejectsGarbageAndPerCoreLines() {
        assertNull(CpuStat.parse("cpu0 1 2 3 4 5 6 7"));
        assertNull(CpuStat.parse("nonsense"));
        assertNull(CpuStat.parse(null));
    }
    @Test public void cpuNoDeltaIsNotAZero() {
        CpuStat a = CpuStat.parse("cpu  1 1 1 1 1 1 1");
        assertEquals(-1, CpuStat.usagePercent(a, a), 0);
    }
    @Test public void memInfo() {
        MemInfo m = MemInfo.parse("MemTotal:  3800000 kB\nMemFree: 200000 kB\nMemAvailable: 1000000 kB\n");
        assertEquals(3800000, m.totalKb);
        assertEquals(2800000, m.usedKb());
    }
    @Test public void memInfoMissingIsMinusOne() {
        assertEquals(-1, MemInfo.parse(null).usedKb());
    }
    @Test public void thermalUnitHeuristic() {
        assertEquals(41.5, ThermalZone.normalize(41500), 0.001);
        assertEquals(38.0, ThermalZone.normalize(38), 0.001);
    }
}
