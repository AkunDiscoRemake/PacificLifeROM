package org.pacificlife.sdk;

import android.content.Context;
import android.util.Log;
import java.util.List;

/**
 * Entry point. Ask what exists instead of assuming it:
 * <pre>
 *   PacificSdk.Runtime rt = PacificSdk.get(context);
 *   if (rt.isAvailable(Feature.EMBEDDED_APP_WINDOWS)) { ... } else { fall back }
 *   Log.i("app", rt.describe());
 * </pre>
 * Answers are computed fresh on every call (permissions and companion state can change).
 */
public final class PacificSdk {
    private PacificSdk() {}

    public static Runtime get(Context ctx) { return new Runtime(ctx, Probe.CompanionState.NONE); }

    /** For hosts that run the companion link: pass its real state. */
    public static Runtime get(Context ctx, Probe.CompanionState companion) { return new Runtime(ctx, companion); }

    public static final class Runtime {
        private final Probe probe;

        Runtime(Context ctx, Probe.CompanionState companion) { this.probe = new AndroidProbe(ctx, companion); }

        public List<FeatureInfo> features() { return FeatureEvaluator.evaluate(probe); }

        public FeatureInfo feature(Feature f) { return FeatureEvaluator.evaluate(f, probe); }

        public boolean isAvailable(Feature f) { return feature(f).isAvailable(); }

        /** Multi-line, human-readable diagnostic of every feature and why. */
        public String describe() {
            StringBuilder sb = new StringBuilder("PacificLifeROM SDK feature report\n");
            for (FeatureInfo i : features()) sb.append("  ").append(i).append('\n');
            return sb.toString();
        }

        public void logTo(String tag) {
            for (String line : describe().split("\n")) Log.i(tag, line);
        }
    }
}
