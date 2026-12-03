package org.pacificlife.sdk;

/** The facts the evaluator needs. Android code implements it from the real device; tests implement it with fakes. */
public interface Probe {
    String deviceCodename();
    boolean hasPackage(String packageName);
    boolean hasClass(String className);
    boolean hasSystemFeature(String name);
    boolean hasPermissionGranted(String permission);
    CompanionState companion();

    /** What the phone link is doing. NONE means the transport is not implemented/started in this build. */
    enum CompanionState { NONE, DISCONNECTED, CONNECTED_STALE, CONNECTED_FRESH }
}
