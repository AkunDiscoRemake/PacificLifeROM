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
    @Test public void thermalUnits() {
        assertEquals(42.1, new ThermalZone("tsens_tz_sensor1", 421).celsius, 0.001);
        assertEquals(41.5, new ThermalZone("x", 41500).celsius, 0.001);
        assertEquals(36.0, new ThermalZone("msm_therm", 36).celsius, 0.001);
    }
    @Test public void implausibleIsNotATemperature() {
        assertTrue(Double.isNaN(new ThermalZone("mpp4_div3", 376).celsius));
    }
    @Test public void unusedOld() {
        
        
    }
}
