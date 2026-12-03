package org.pacificlife.sdk;

import org.pacificlife.core.FeatureStatus;

/**
 * Everything an app may ask about. {@link #maturity} is OUR evidence for the feature (see FeatureStatus); the runtime
 * answer about THIS device is a separate thing: {@link FeatureInfo#availability}. A feature can be mature and
 * unavailable (no companion connected) or available and experimental (embedded windows).
 */
public enum Feature {
    NATIVE_3DOF("Native 3DoF head tracking through the stock VrApi (provided by the firmware, not by this project)", FeatureStatus.IMPLEMENTED),
    ANDROID_MULTI_WINDOW("Android's own freeform / split-screen windowing", FeatureStatus.IMPLEMENTED),
    EMBEDDED_APP_WINDOWS("Several real Android apps inside one panel via ActivityView (needs a /system/priv-app host)", FeatureStatus.EXPERIMENTAL),
    COMPANION_HAND_TRACKING("Hand landmarks from a paired smartphone (protocol exists; phone app and transport do not)", FeatureStatus.EXPERIMENTAL),
    COMPANION_6DOF("Position tracking from a paired smartphone (not implemented; a phone pose is not a headset pose)", FeatureStatus.BLOCKED),
    FLOATING_HOME_PANELS("Independent floating app windows in the VR Home (VrShell only binds panel services it knows by name)", FeatureStatus.BLOCKED),
    LOCAL_HOME_ENVIRONMENTS("Locally served Home environments (stopped; the Home only talks validated HTTPS)", FeatureStatus.BLOCKED);

    public final String description;
    public final FeatureStatus maturity;

    Feature(String description, FeatureStatus maturity) {
        this.description = description;
        this.maturity = maturity;
    }
}
