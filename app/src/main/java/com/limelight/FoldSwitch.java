package com.limelight;

/** One instance per stream. Only a stable change to a known panel can trigger a restart. */
final class FoldSwitch {
    static final long SETTLE_MS = 800;
    private final FoldProfile initial;
    private FoldProfile candidate;
    private long sinceMs;
    private boolean committed;

    FoldSwitch(FoldProfile initial) {
        this.initial = initial;
    }

    void cancelPending() {
        candidate = null;
    }

    /** Returns -1 to stop checking, 0 to reconnect once, or the delay before rechecking. */
    long observe(FoldProfile current, long nowMs) {
        if (committed || initial == null || current == null || current == initial) {
            cancelPending();
            return -1;
        }
        if (candidate != current) {
            candidate = current;
            sinceMs = nowMs;
        }
        long remaining = SETTLE_MS - (nowMs - sinceMs);
        if (remaining > 0) {
            return remaining;
        }
        committed = true;
        return 0;
    }
}
