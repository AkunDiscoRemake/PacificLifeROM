package org.pacificlife.performance;

import java.util.ArrayList;
import java.util.List;
import org.pacificlife.core.perf.ThermalZone;

/** One reading of what the kernel exposes to an unprivileged app. Anything unreadable stays null/-1: nothing is invented. */
final class Snapshot {
    double cpuPercent = -1;                       // -1 = still measuring (needs two samples)
    final List<Long> coreKhz = new ArrayList<>(); // null entry = unreadable
    final List<Long> coreMaxKhz = new ArrayList<>();
    long ramUsedMb = -1, ramTotalMb = -1;
    Long gpuHz;                                   // kgsl gpuclk
    final List<ThermalZone> zones = new ArrayList<>();
}
