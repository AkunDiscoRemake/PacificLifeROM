package org.pacificlife.performance;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;

import java.util.Locale;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.ThemePrefs;

/**
 * Pacific Performance: a read-only monitor. It shows only what the kernel exposes to an unprivileged app; anything unreadable
 * is shown as unavailable and never estimated. It changes no governor, frequency or thermal limit.
 * The same numbers also go to logcat (tag PacificPerf) because VR panels cannot be screenshotted.
 */
public class MainActivity extends Activity {
    private static final long PERIOD_MS = 1000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Sampler sampler = new Sampler();
    private FrameLayout holder;
    private Theme theme;
    private int ticks;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            Snapshot s = sampler.sample();
            holder.removeAllViews();
            holder.addView(PerformanceScreen.build(MainActivity.this, theme, s, new View.OnClickListener() {
                @Override public void onClick(View v) { theme = theme.other(); ThemePrefs.set(MainActivity.this, theme); }
            }));
            if (++ticks % 5 == 1) log(s);
            handler.postDelayed(this, PERIOD_MS);
        }
    };

    private static void log(Snapshot s) {
        Log.i("PacificPerf", String.format(Locale.US, "cpu=%s ram=%d/%dMB gpu=%s cores=%s hottest=%s",
                s.cpuPercent < 0 ? "measuring" : String.format(Locale.US, "%.1f%%", s.cpuPercent), s.ramUsedMb, s.ramTotalMb,
                s.gpuHz == null ? "n/a" : (s.gpuHz / 1000000) + "MHz", s.coreKhz,
                s.zones.isEmpty() ? "n/a" : s.zones.get(0).name + "=" + String.format(Locale.US, "%.1fC", s.zones.get(0).celsius)));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme = ThemePrefs.get(this);
        holder = new FrameLayout(this);
        setContentView(holder);
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }
}
