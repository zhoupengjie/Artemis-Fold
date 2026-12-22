package com.limelight;

import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Display;

import com.limelight.preferences.PreferenceConfiguration;

/** Observes only the phone's built-in display for one foreground Game activity. */
final class FoldDisplayMonitor implements DisplayManager.DisplayListener {
    private final DisplayManager displays;
    private final Handler handler;
    private final FoldSwitch transition;
    private final FoldProfile initialPanel;
    private final Runnable reconnect;
    private final Runnable check = this::checkPanel;
    private boolean listening;

    static FoldProfile readPanel(Display display) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || display == null ||
                display.getDisplayId() != Display.DEFAULT_DISPLAY ||
                !display.isValid() || display.getState() != Display.STATE_ON) {
            return null;
        }
        Display.Mode mode = display.getMode();
        return FoldProfile.forPanel(mode.getPhysicalWidth(), mode.getPhysicalHeight());
    }

    static FoldDisplayMonitor configure(Display display, DisplayManager displays, Handler handler,
                                        PreferenceConfiguration config, boolean virtualDisplay,
                                        Runnable reconnect) {
        if (!config.foldAutoSwitch || !virtualDisplay || config.renderMode != 0) {
            return null;
        }
        FoldProfile profile = readPanel(display);
        if (profile == null) {
            return null;
        }

        // This object is private to the stream. Never edit shared preferences or saved profiles.
        config.width = profile.width;
        config.height = profile.height;
        config.fps = FoldProfile.FPS;
        config.bitrate = profile.bitrateKbps;
        config.resolutionScaleFactor = 100;
        // The cover starts in landscape even when launched from a portrait app list.
        // Only swap the dimensions for portrait sessions on the inner panel.
        config.autoOrientation = profile == FoldProfile.INNER;
        config.autoInvertVideoResolution = config.autoOrientation;
        return new FoldDisplayMonitor(displays, handler, profile, reconnect);
    }

    private FoldDisplayMonitor(DisplayManager displays, Handler handler, FoldProfile profile,
                               Runnable reconnect) {
        this.displays = displays;
        this.handler = handler;
        this.initialPanel = profile;
        this.transition = new FoldSwitch(profile);
        this.reconnect = reconnect;
    }

    boolean locksLandscape() {
        return initialPanel == FoldProfile.COVER;
    }

    void start() {
        if (!listening) {
            listening = true;
            displays.registerDisplayListener(this, handler);
        }
        checkPanel();
    }

    void stop() {
        if (listening) {
            listening = false;
            displays.unregisterDisplayListener(this);
        }
        handler.removeCallbacks(check);
        transition.cancelPending();
    }

    private void checkPanel() {
        if (!listening) {
            return;
        }
        handler.removeCallbacks(check);
        FoldProfile panel = readPanel(displays.getDisplay(Display.DEFAULT_DISPLAY));
        long delay = transition.observe(panel, SystemClock.uptimeMillis());
        if (delay > 0) {
            handler.postDelayed(check, delay);
        } else if (delay == 0) {
            stop();
            reconnect.run();
        }
    }

    @Override public void onDisplayChanged(int id) {
        if (id == Display.DEFAULT_DISPLAY) {
            checkPanel();
        }
    }

    @Override public void onDisplayAdded(int id) { onDisplayChanged(id); }
    @Override public void onDisplayRemoved(int id) { onDisplayChanged(id); }
}
