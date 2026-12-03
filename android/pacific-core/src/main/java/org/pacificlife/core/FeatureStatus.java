package org.pacificlife.core;

/**
 * Development maturity of a PacificLifeROM feature. This is about OUR evidence, not about
 * what the running device supports (see {@link Capability} for that).
 * HARDWARE_TESTED may only be assigned after a real run on an Oculus Go.
 */
public enum FeatureStatus {
    IMPLEMENTED, COMPILED, EMULATOR_TESTED, HARDWARE_TESTED, EXPERIMENTAL, BLOCKED
}
