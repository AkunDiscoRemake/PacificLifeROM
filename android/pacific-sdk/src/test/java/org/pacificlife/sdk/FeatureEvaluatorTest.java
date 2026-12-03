package org.pacificlife.sdk;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import org.pacificlife.core.Capability.Availability;
import org.pacificlife.core.FeatureStatus;

public class FeatureEvaluatorTest {
    /** A configurable fake device. */
    static final class Fake implements Probe {
        String device = "pacific";
        Set<String> packages = new HashSet<>(Arrays.asList("com.oculus.vrshell"));
        Set<String> classes = new HashSet<>();
        Set<String> sysFeatures = new HashSet<>();
        Set<String> perms = new HashSet<>();
        CompanionState companion = CompanionState.NONE;
        public String deviceCodename() { return device; }
        public boolean hasPackage(String p) { return packages.contains(p); }
        public boolean hasClass(String c) { return classes.contains(c); }
        public boolean hasSystemFeature(String f) { return sysFeatures.contains(f); }
        public boolean hasPermissionGranted(String p) { return perms.contains(p); }
        public CompanionState companion() { return companion; }
    }

    private static FeatureInfo get(List<FeatureInfo> l, Feature f) {
        for (FeatureInfo i : l) if (i.feature == f) return i;
        throw new AssertionError(f);
    }

    @Test public void goLikeDeviceHas3DofButNothingExperimental() {
        List<FeatureInfo> r = FeatureEvaluator.evaluate(new Fake());
        assertEquals(Availability.AVAILABLE, get(r, Feature.NATIVE_3DOF).availability);
        assertEquals(Availability.UNAVAILABLE, get(r, Feature.ANDROID_MULTI_WINDOW).availability);   // measured on the real Go
        assertEquals(Availability.UNAVAILABLE, get(r, Feature.EMBEDDED_APP_WINDOWS).availability);
        assertEquals(Availability.UNAVAILABLE, get(r, Feature.COMPANION_HAND_TRACKING).availability);
    }
    @Test public void aPhoneNamedLikeNothingGetsNo3Dof() {
        Fake f = new Fake();
        f.device = "walleye";
        f.packages.clear();
        assertEquals(Availability.UNAVAILABLE, FeatureEvaluator.evaluate(Feature.NATIVE_3DOF, f).availability);
    }
    @Test public void theModelNameAloneIsNotEnough() {
        Fake f = new Fake();
        f.packages.clear();   // codename says pacific, but the stock shell is missing
        FeatureInfo i = FeatureEvaluator.evaluate(Feature.NATIVE_3DOF, f);
        assertEquals(Availability.UNAVAILABLE, i.availability);
        assertTrue(i.evidence.contains("absent"));
    }
    @Test public void embeddedWindowsNeedBothTheClassAndThePrivilegedPermission() {
        Fake f = new Fake();
        f.classes.add("android.app.ActivityView");
        assertEquals(Availability.UNAVAILABLE, FeatureEvaluator.evaluate(Feature.EMBEDDED_APP_WINDOWS, f).availability);   // ordinary app: no permission
        f.perms.add("android.permission.MANAGE_ACTIVITY_STACKS");
        assertEquals(Availability.AVAILABLE, FeatureEvaluator.evaluate(Feature.EMBEDDED_APP_WINDOWS, f).availability);       // priv-app
        f.classes.clear();
        assertEquals(Availability.UNAVAILABLE, FeatureEvaluator.evaluate(Feature.EMBEDDED_APP_WINDOWS, f).availability);
    }
    @Test public void companionStatesMapToAvailability() {
        Fake f = new Fake();
        for (Probe.CompanionState s : Probe.CompanionState.values()) {
            f.companion = s;
            boolean avail = FeatureEvaluator.evaluate(Feature.COMPANION_HAND_TRACKING, f).isAvailable();
            assertEquals(s.name(), s == Probe.CompanionState.CONNECTED_FRESH, avail);
        }
    }
    @Test public void aBlockedFeatureIsNeverAvailableWhateverTheProbeSays() {
        Fake f = new Fake();
        f.sysFeatures.add("android.software.freeform_window_management");
        f.classes.add("android.app.ActivityView");
        f.perms.add("android.permission.MANAGE_ACTIVITY_STACKS");
        f.companion = Probe.CompanionState.CONNECTED_FRESH;
        for (FeatureInfo i : FeatureEvaluator.evaluate(f)) {
            if (i.maturity == FeatureStatus.BLOCKED) assertFalse(i.feature + " must not be available", i.isAvailable());
        }
    }
    @Test public void theGuardActuallyDowngradesABlockedFeatureThatSomehowReadsAvailable() {
        // None of today's rules can produce this, so exercise the guard directly: it is the safety net for future edits.
        FeatureInfo forged = new FeatureInfo(Feature.FLOATING_HOME_PANELS, Availability.AVAILABLE, "pretend");
        assertTrue(forged.isAvailable());
        FeatureInfo checked = FeatureEvaluator.guard(forged);
        assertEquals(Availability.UNAVAILABLE, checked.availability);
        assertTrue(checked.evidence.contains("blocked"));
        // and it must NOT touch a legitimately available, non-blocked feature
        FeatureInfo ok = new FeatureInfo(Feature.NATIVE_3DOF, Availability.AVAILABLE, "fine");
        assertSame(ok, FeatureEvaluator.guard(ok));
    }
    @Test public void everyAnswerCarriesEvidence() {
        for (FeatureInfo i : FeatureEvaluator.evaluate(new Fake())) assertTrue(i.feature + " has no evidence", i.evidence != null && i.evidence.length() > 5);
    }
    @Test public void everyFeatureIsEvaluated() {
        assertEquals(Feature.values().length, FeatureEvaluator.evaluate(new Fake()).size());
    }
}
