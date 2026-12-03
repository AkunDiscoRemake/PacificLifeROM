package org.pacificlife.core.companion;

/** Why a frame was refused. Every reason means "drop it"; none is recoverable by guessing. */
public final class FrameException extends Exception {
    public enum Reason { BAD_MAGIC, TOO_LARGE, TRUNCATED, BAD_TAG, REPLAY, BAD_PAYLOAD }

    public final Reason reason;

    public FrameException(Reason reason, String detail) {
        super(reason + ": " + detail);
        this.reason = reason;
    }
}
