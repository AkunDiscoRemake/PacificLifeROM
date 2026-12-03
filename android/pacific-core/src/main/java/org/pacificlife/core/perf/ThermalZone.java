package org.pacificlife.core.perf;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One /sys/class/thermal/thermal_zoneN entry. Always keeps the raw kernel value. */
public final class ThermalZone {
    public final String name;
    public final long raw;
    /** Degrees C, or NaN when the value is not a plausible temperature. */
    public final double celsius;
    /** How the unit was decided, so the UI never presents a guess as a measurement. */
    public final String unitBasis;

    public ThermalZone(String name, long raw) {
        this.name = name;
        this.raw = raw;
        double c;
        String basis;
        if (name.startsWith("tsens_tz_sensor")) {
            // Measured on a real Oculus Go (2026-12-03): raw 421..511 while the board
            // thermistors read 29..39 C, so these report tenths of a degree. INFERRED from
            // that correlation, not from kernel documentation.
            c = raw / 10.0;
            basis = "0.1C inferred";
        } else if (Math.abs(raw) >= 1000) {
            c = raw / 1000.0;
            basis = "milli-C guess";
        } else {
            c = raw;
            basis = "whole C guess";
        }
        if (c > 150 || c < -50) { // e.g. mpp4_div3 = 376 on the Go: an ADC channel, not a temperature
            c = Double.NaN;
            basis = "implausible, not shown as temperature";
        }
        this.celsius = c;
        this.unitBasis = basis;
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
            zones.add(new ThermalZone(type == null ? d.getName() : type.trim(), raw));
        }
        return zones;
    }
}
