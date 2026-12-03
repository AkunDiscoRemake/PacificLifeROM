package org.pacificlife.core.perf;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One /sys/class/thermal/thermal_zoneN entry. */
public final class ThermalZone {
    public final String name;
    public final double celsius;

    public ThermalZone(String name, double celsius) { this.name = name; this.celsius = celsius; }

    /**
     * Kernels disagree on the unit of "temp": mainline uses millidegrees, some Qualcomm
     * zones report whole degrees. HEURISTIC: |value| >= 1000 is treated as millidegrees.
     * It is a guess, so the UI shows the raw value too.
     */
    public static double normalize(long raw) {
        return Math.abs(raw) >= 1000 ? raw / 1000.0 : (double) raw;
    }

    public static List<ThermalZone> readAll(File thermalRoot) {
        List<ThermalZone> zones = new ArrayList<>();
        File[] dirs = thermalRoot.listFiles((d, n) -> n.startsWith("thermal_zone"));
        if (dirs == null) return zones; // not listable: report nothing rather than invent
        Arrays.sort(dirs);
        for (File d : dirs) {
            Long raw = SysfsReader.readLong(new File(d, "temp"));
            if (raw == null) continue;
            String type = SysfsReader.readFirstLine(new File(d, "type"));
            zones.add(new ThermalZone(type == null ? d.getName() : type.trim(), normalize(raw)));
        }
        return zones;
    }
}
