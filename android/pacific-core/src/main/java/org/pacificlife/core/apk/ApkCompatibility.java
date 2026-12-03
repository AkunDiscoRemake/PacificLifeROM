package org.pacificlife.core.apk;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure decision logic: can this APK run on this device? Kept free of Android classes so
 * it is unit-tested on the host. Android 7.1.1 (API 25) cannot run apps whose minSdk is
 * higher, nor native code for an ABI the device lacks; nothing here "bypasses" a check.
 */
public final class ApkCompatibility {
    public enum Level { COMPATIBLE, WARNING, INCOMPATIBLE }

    public static final class Result {
        public final Level level;
        public final List<String> reasons;
        Result(Level level, List<String> reasons) { this.level = level; this.reasons = reasons; }
    }

    private ApkCompatibility() {}

    /** @param apkAbis ABIs found under lib/ in the APK; empty means no native code. */
    public static Result evaluate(int minSdk, int targetSdk, List<String> apkAbis,
                                  int deviceSdk, List<String> deviceAbis) {
        Level level = Level.COMPATIBLE;
        List<String> why = new ArrayList<>();
        if (minSdk > deviceSdk) {
            level = Level.INCOMPATIBLE;
            why.add("Requires Android API " + minSdk + " but the device runs API " + deviceSdk);
        }
        if (!apkAbis.isEmpty()) {
            boolean ok = false;
            for (String a : apkAbis) if (deviceAbis.contains(a)) { ok = true; break; }
            if (!ok) {
                level = Level.INCOMPATIBLE;
                why.add("Native libraries only for " + apkAbis + "; device supports " + deviceAbis);
            }
        }
        if (level != Level.INCOMPATIBLE && targetSdk > deviceSdk) {
            level = Level.WARNING;
            why.add("Built for API " + targetSdk + " (> " + deviceSdk
                    + "); it may call APIs missing on this device");
        }
        if (why.isEmpty()) why.add("No incompatibility detected (this is not a guarantee it runs)");
        return new Result(level, why);
    }
}
