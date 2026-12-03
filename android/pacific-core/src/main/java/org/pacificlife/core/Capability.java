package org.pacificlife.core;

/** One runtime-detected fact about the device, with the evidence it was based on. */
public final class Capability {
    public enum Availability { AVAILABLE, UNAVAILABLE, UNKNOWN }

    public final String id;
    public final Availability availability;
    public final String evidence;

    public Capability(String id, Availability availability, String evidence) {
        this.id = id;
        this.availability = availability;
        this.evidence = evidence;
    }

    @Override public String toString() { return id + " = " + availability + "  (" + evidence + ")"; }
}
