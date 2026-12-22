package com.limelight;

import android.app.Application;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;

import com.limelight.preferences.PreferenceConfiguration;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowDisplayManager.ModeBuilder;

import java.time.Duration;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, application = Application.class)
@LooperMode(LooperMode.Mode.PAUSED)
public class FoldDisplayMonitorTest {
    private Display display;
    private DisplayManager manager;
    private PreferenceConfiguration prefs;
    private Handler main;
    private int reconnects;

    @Before public void setup() {
        main = new Handler(Looper.getMainLooper());
        manager = mock(DisplayManager.class);
        display = mock(Display.class);
        when(manager.getDisplay(Display.DEFAULT_DISPLAY)).thenReturn(display);
        when(display.getDisplayId()).thenReturn(Display.DEFAULT_DISPLAY);
        when(display.isValid()).thenReturn(true);
        when(display.getState()).thenReturn(Display.STATE_ON);
        setMode(1080, 2520);
        prefs = new PreferenceConfiguration();
        prefs.foldAutoSwitch = true;
        prefs.width = 1920;
        prefs.height = 1080;
        prefs.meteredBitrate = 3000;
    }

    private void setMode(int width, int height) {
        Display.Mode mode = ModeBuilder.modeBuilder(1).setWidth(width).setHeight(height)
                .setRefreshRate(120).build();
        when(display.getMode()).thenReturn(mode);
    }

    private FoldDisplayMonitor create(boolean virtual) {
        return FoldDisplayMonitor.configure(display, manager, main, prefs, virtual, () -> reconnects++);
    }

    @Test public void appliesOnlyToTheVirtualDisplayStreamAndKeepsMeteredLimit() {
        assertNotNull(create(true));
        assertEquals(2412, prefs.width);
        assertEquals(1080, prefs.height);
        assertEquals(33000, prefs.bitrate);
        assertEquals(3000, prefs.meteredBitrate);
        assertFalse(prefs.autoOrientation);
        assertFalse(prefs.autoInvertVideoResolution);
        setMode(2256, 2504);
        assertNotNull(create(true));
        assertTrue(prefs.autoOrientation && prefs.autoInvertVideoResolution);
        assertEquals(2504, prefs.width);
        assertEquals(2256, prefs.height);
        assertEquals(50500, prefs.bitrate);
        assertEquals(90f, prefs.fps, 0f);
        assertEquals(100, prefs.resolutionScaleFactor);
    }

    @Test public void portraitCoverAlwaysRequestsLandscapeAndUnfoldRestoresOrientation() {
        prefs.autoOrientation = prefs.autoInvertVideoResolution = true;
        for (int[] dimensions : new int[][] {{1080, 2520}, {2520, 1080}}) {
            setMode(dimensions[0], dimensions[1]);
            assertTrue(create(true).locksLandscape());
            assertFalse(prefs.autoOrientation);
            assertFalse(prefs.autoInvertVideoResolution);
            assertEquals(2412, prefs.width);
            assertEquals(1080, prefs.height);
        }
        setMode(2256, 2504);
        assertFalse(create(true).locksLandscape());
        assertTrue(prefs.autoOrientation);
        assertTrue(prefs.autoInvertVideoResolution);
    }

    @Test public void leavingFoldModeDoesNotOverrideManualOrientation() {
        prefs.autoOrientation = prefs.autoInvertVideoResolution = true;
        assertNull(create(false));
        prefs.foldAutoSwitch = false;
        assertNull(create(true));
        assertTrue(prefs.autoOrientation);
        assertTrue(prefs.autoInvertVideoResolution);
    }

    @Test public void unsupportedModesAndOptOutLeaveSettingsAlone() {
        assertNull(create(false));
        prefs.foldAutoSwitch = false;
        assertNull(create(true));
        prefs.foldAutoSwitch = true;
        prefs.renderMode = 1;
        assertNull(create(true));
        prefs.renderMode = 0;
        when(display.getDisplayId()).thenReturn(7);
        assertNull(create(true));
        when(display.getDisplayId()).thenReturn(Display.DEFAULT_DISPLAY);
        setMode(1080, 1920);
        assertNull(create(true));
        assertEquals(1920, prefs.width);
        assertFalse(prefs.autoOrientation);
    }

    @Test public void stableChangeReconnectsOnceAndUnregisters() {
        FoldDisplayMonitor monitor = create(true);
        monitor.start();
        monitor.start();
        verify(manager).registerDisplayListener(monitor, main);
        setMode(2256, 2504);
        monitor.onDisplayChanged(7);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        assertEquals(0, reconnects);
        monitor.onDisplayChanged(Display.DEFAULT_DISPLAY);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(799));
        assertEquals(0, reconnects);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1));
        verify(manager).unregisterDisplayListener(monitor);
        monitor.onDisplayChanged(Display.DEFAULT_DISPLAY);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        assertEquals(1, reconnects);
    }

    @Test public void stoppingOrTurningOffDisplayCancelsPendingWork() {
        FoldDisplayMonitor monitor = create(true);
        monitor.start();
        setMode(2256, 2504);
        monitor.onDisplayChanged(Display.DEFAULT_DISPLAY);
        when(display.getState()).thenReturn(Display.STATE_OFF);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        assertEquals(0, reconnects);
        when(display.getState()).thenReturn(Display.STATE_ON);
        monitor.onDisplayChanged(Display.DEFAULT_DISPLAY);
        monitor.stop();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        assertEquals(0, reconnects);
    }
}
