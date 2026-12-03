package org.pacificlife.sdk;

import org.pacificlife.core.Capability.Availability;
import org.pacificlife.core.FeatureStatus;

/** The answer for one feature on THIS device, with the reason behind it. */
public final class FeatureInfo {
    public final Feature feature;
    public final Availability availability;
    public final FeatureStatus maturity;
    public final String evidence;

    public FeatureInfo(Feature feature, Availability availability, String evidence) {
        this.feature = feature;
        this.availability = availability;
        this.maturity = feature.maturity;
        this.evidence = evidence;
    }

    public boolean isAvailable() { return availability == Availability.AVAILABLE; }

    @Override public String toString() {
        return String.format("%-24s %-11s [%s]  %s", feature, availability, maturity, evidence);
    }
}
