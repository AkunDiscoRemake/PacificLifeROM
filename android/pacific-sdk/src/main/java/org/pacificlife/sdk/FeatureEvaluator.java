package org.pacificlife.sdk;

import java.util.ArrayList;
import java.util.List;
import org.pacificlife.core.Capability.Availability;
import org.pacificlife.core.FeatureStatus;

/**
 * Pure decision logic: Probe facts in, per-feature answers out. Rules that must never be violated:
 *  * a feature whose maturity is BLOCKED is never reported AVAILABLE, whatever the probe says;
 *  * nothing is inferred from the device model alone: the stock shell package must also be present;
 *  * every answer carries the evidence it is based on.
 */
public final class FeatureEvaluator {
    private FeatureEvaluator() {}

    public static List<FeatureInfo> evaluate(Probe p) {
        List<FeatureInfo> out = new ArrayList<>();
        for (Feature f : Feature.values()) out.add(guard(evaluateOne(f, p)));
        return out;
    }

    public static FeatureInfo evaluate(Feature f, Probe p) { return guard(evaluateOne(f, p)); }

    /** Package-private so a test can feed it an impossible "available" answer for a BLOCKED feature. */
    static FeatureInfo guard(FeatureInfo i) {
        if (i.maturity == FeatureStatus.BLOCKED && i.availability == Availability.AVAILABLE) {
            return new FeatureInfo(i.feature, Availability.UNAVAILABLE, "blocked in this build (probe said available: ignored)");
        }
        return i;
    }

    private static FeatureInfo evaluateOne(Feature f, Probe p) {
        switch (f) {
            case NATIVE_3DOF: {
                boolean codename = "pacific".equals(p.deviceCodename());
                boolean shell = p.hasPackage("com.oculus.vrshell");
                if (codename && shell) return new FeatureInfo(f, Availability.AVAILABLE, "device 'pacific' and com.oculus.vrshell installed");
                return new FeatureInfo(f, Availability.UNAVAILABLE, "device='" + p.deviceCodename() + "', vrshell " + (shell ? "present" : "absent"));
            }
            case ANDROID_MULTI_WINDOW: {
                boolean ff = p.hasSystemFeature("android.software.freeform_window_management");
                return new FeatureInfo(f, ff ? Availability.AVAILABLE : Availability.UNAVAILABLE,
                        "hasSystemFeature(freeform_window_management)=" + ff + " (the stock Oculus Go reports it absent)");
            }
            case EMBEDDED_APP_WINDOWS: {
                boolean cls = p.hasClass("android.app.ActivityView");
                boolean perm = p.hasPermissionGranted("android.permission.MANAGE_ACTIVITY_STACKS");
                if (cls && perm) return new FeatureInfo(f, Availability.AVAILABLE, "ActivityView present and MANAGE_ACTIVITY_STACKS granted (priv-app)");
                return new FeatureInfo(f, Availability.UNAVAILABLE, "ActivityView " + (cls ? "present" : "absent") + ", MANAGE_ACTIVITY_STACKS " + (perm ? "granted" : "NOT granted (only /system/priv-app gets it)"));
            }
            case COMPANION_HAND_TRACKING: {
                switch (p.companion()) {
                    case CONNECTED_FRESH: return new FeatureInfo(f, Availability.AVAILABLE, "companion connected, data fresh");
                    case CONNECTED_STALE: return new FeatureInfo(f, Availability.UNAVAILABLE, "companion connected but data stale: use native tracking only");
                    case DISCONNECTED:    return new FeatureInfo(f, Availability.UNAVAILABLE, "companion disconnected: use native tracking only");
                    default:              return new FeatureInfo(f, Availability.UNAVAILABLE, "no companion transport in this build");
                }
            }
            case COMPANION_6DOF:
                return new FeatureInfo(f, Availability.UNAVAILABLE, "not implemented: a phone's pose is not the headset's pose");
            case FLOATING_HOME_PANELS:
                return new FeatureInfo(f, Availability.UNAVAILABLE, "VrShell binds only panel services it knows by name (measured)");
            case LOCAL_HOME_ENVIRONMENTS:
                return new FeatureInfo(f, Availability.UNAVAILABLE, "stopped: Home needs a trusted HTTPS endpoint");
            default:
                return new FeatureInfo(f, Availability.UNKNOWN, "no rule");
        }
    }
}
