package com.limelight;

/**
 * Stream requests in landscape coordinates. Display.Mode describes the panel,
 * not the app window, so multi-window bounds and cutouts cannot select a preset.
 */
enum FoldProfile {
    INNER(2504, 2256, 2504, 50500),
    COVER(2520, 1080, 2412, 33000);

    static final int FPS = 90;
    final int panelLongEdge;
    final int height;
    final int width;
    final int bitrateKbps;

    FoldProfile(int panelLongEdge, int shortEdge, int streamLongEdge, int bitrateKbps) {
        this.panelLongEdge = panelLongEdge;
        this.height = shortEdge;
        this.width = streamLongEdge;
        this.bitrateKbps = bitrateKbps;
    }

    static FoldProfile forPanel(int width, int height) {
        int longer = Math.max(width, height);
        int shorter = Math.min(width, height);
        for (FoldProfile profile : values()) {
            if (profile.panelLongEdge == longer && profile.height == shorter) {
                return profile;
            }
        }
        return null;
    }
}
