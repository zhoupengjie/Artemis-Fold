package com.limelight;

import org.junit.Test;

import static com.limelight.FoldProfile.COVER;
import static com.limelight.FoldProfile.INNER;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class FoldSwitchTest {
    @Test public void presetsUsePhysicalPanelDimensionsInEitherOrientation() {
        assertSame(INNER, FoldProfile.forPanel(2256, 2504));
        assertSame(INNER, FoldProfile.forPanel(2504, 2256));
        assertSame(COVER, FoldProfile.forPanel(1080, 2520));
        assertSame(COVER, FoldProfile.forPanel(2520, 1080));
        assertEquals(2504, INNER.width);
        assertEquals(2256, INNER.height);
        assertEquals(50500, INNER.bitrateKbps);
        assertEquals(2412, COVER.width);
        assertEquals(1080, COVER.height);
        assertEquals(33000, COVER.bitrateKbps);
        assertEquals(90, FoldProfile.FPS);
    }

    @Test public void unknownOrInsetWindowIsNotAPanel() {
        assertNull(FoldProfile.forPanel(0, 0));
        assertNull(FoldProfile.forPanel(1920, 1080));
        assertNull(FoldProfile.forPanel(1080, 2412));
        assertNull(FoldProfile.forPanel(2256, 2503));
    }

    @Test public void ignoresRotationRefreshAndDuplicateCallbacks() {
        FoldSwitch change = new FoldSwitch(COVER);
        assertEquals(-1, change.observe(FoldProfile.forPanel(2520, 1080), 12));
        assertEquals(-1, change.observe(FoldProfile.forPanel(1080, 2520), 34));
        assertEquals(-1, change.observe(COVER, 5000));
    }

    @Test public void bothDirectionsRequireAStablePanelAndCommitOncePerStream() {
        checkTransition(INNER, COVER);
        checkTransition(COVER, INNER);
    }

    private void checkTransition(FoldProfile from, FoldProfile to) {
        FoldSwitch change = new FoldSwitch(from);
        assertEquals(800, change.observe(to, 200));
        assertEquals(700, change.observe(to, 300));
        assertEquals(1, change.observe(to, 999));
        assertEquals(0, change.observe(to, 1000));
        assertEquals(-1, change.observe(to, 1001));
        assertEquals(-1, change.observe(from, 3000));
        assertEquals(-1, change.observe(to, 5000));
    }

    @Test public void rapidReversalAndDisplayOffCancelPendingReconnects() {
        FoldSwitch change = new FoldSwitch(INNER);
        assertEquals(800, change.observe(COVER, 0));
        assertEquals(-1, change.observe(INNER, 500));
        assertEquals(800, change.observe(COVER, 700));
        assertEquals(-1, change.observe(null, 1200));
        assertEquals(800, change.observe(COVER, 2000));
    }

    @Test public void resumingStartsAFreshStabilityWindow() {
        FoldSwitch change = new FoldSwitch(COVER);
        change.observe(INNER, 100);
        change.cancelPending();
        assertEquals(800, change.observe(INNER, 8000));
        assertEquals(0, change.observe(INNER, 8800));
    }
}
