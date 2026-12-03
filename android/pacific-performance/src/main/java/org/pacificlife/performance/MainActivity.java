package org.pacificlife.performance;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.List;
import java.util.Locale;

import org.pacificlife.core.Capability;
import org.pacificlife.core.CapabilityProbe;
import org.pacificlife.core.perf.CpuStat;
import org.pacificlife.core.perf.MemInfo;
import org.pacificlife.core.perf.SysfsReader;
import org.pacificlife.core.perf.ThermalZone;

/**
 * Pacific Performance (first milestone): a read-only monitor. It shows only what the
 * kernel actually exposes to an unprivileged app; anything unreadable is printed as
 * "unavailable" and never estimated. It changes no governor, frequency or thermal limit.
 */
public class MainActivity extends Activity {
    private static final long PERIOD_MS = 1000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView view;
    private CpuStat prevCpu;
    private int ticks;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            String report = buildReport();
            view.setText(report);
            if (++ticks % 5 == 1) for (String l : report.split("\n")) android.util.Log.i("PacificPerf", l); // diagnostic: VR panels cannot be screenshotted
            handler.postDelayed(this, PERIOD_MS);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        view = new TextView(this);
        view.setTextSize(14f);
        view.setTypeface(android.graphics.Typeface.MONOSPACE);
        view.setPadding(24, 24, 24, 24);
        ScrollView sv = new ScrollView(this);
        sv.addView(view);
        setContentView(sv);
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }

    private String buildReport() {
        StringBuilder sb = new StringBuilder("PACIFIC PERFORMANCE (read-only)\n\n");

        CpuStat cur = CpuStat.parse(SysfsReader.readFirstLine(new File("/proc/stat")));
        if (cur == null) sb.append("CPU usage : unavailable (/proc/stat unreadable)\n");
        else {
            double u = prevCpu == null ? -1 : CpuStat.usagePercent(prevCpu, cur);
            sb.append(u < 0 ? "CPU usage : measuring...\n" : String.format(Locale.US, "CPU usage : %.1f %%\n", u));
            prevCpu = cur;
        }

        MemInfo m = MemInfo.parse(SysfsReader.readAll(new File("/proc/meminfo")));
        if (m.usedKb() < 0) sb.append("RAM       : unavailable\n");
        else sb.append(String.format(Locale.US, "RAM       : %d / %d MB used\n", m.usedKb() / 1024, m.totalKb / 1024));

        sb.append("\nCPU frequencies (scaling_cur_freq):\n");
        int cores = Runtime.getRuntime().availableProcessors();
        for (int i = 0; i < cores; i++) {
            Long khz = SysfsReader.readLong(new File("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq"));
            sb.append(String.format(Locale.US, "  cpu%d: %s\n", i, khz == null ? "unavailable" : (khz / 1000) + " MHz"));
        }

        // Adreno exposes its clock through kgsl; on many builds an app cannot read it.
        Long gpu = SysfsReader.readLong(new File("/sys/class/kgsl/kgsl-3d0/gpuclk"));
        sb.append("GPU clock : ").append(gpu == null ? "unavailable" : (gpu / 1000000) + " MHz").append('\n');

        sb.append("\nThermal zones (unit: see tag; raw always shown):\n");
        List<ThermalZone> zones = ThermalZone.readAll(new File("/sys/class/thermal"));
        if (zones.isEmpty()) sb.append("  unavailable (not listable/readable)\n");
        for (ThermalZone z : zones) sb.append(String.format(Locale.US, "  %-22s %5.1f C  raw=%d [%s]\n", z.name, z.celsius, z.raw, z.unitBasis));

        sb.append("\nCapabilities:\n");
        for (Capability c : CapabilityProbe.probe(this)) sb.append("  ").append(c).append('\n');
        return sb.toString();
    }
}
