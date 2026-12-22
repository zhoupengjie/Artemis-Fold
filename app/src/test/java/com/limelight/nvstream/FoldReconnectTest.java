package com.limelight.nvstream;

import com.limelight.nvstream.http.HostHttpResponseException;

import org.junit.Test;

import static org.junit.Assert.*;

public class FoldReconnectTest {
    @Test public void waitForVirtualDesktopTeardownBeforeLaunching() {
        assertEquals(FoldReconnect.Action.WAIT, FoldReconnect.decide(0, "desk", 7, "desk", false));
        assertEquals(FoldReconnect.Action.WAIT, FoldReconnect.decide(0, "desk", 7, "desk", true));
        assertEquals(FoldReconnect.Action.LAUNCH, FoldReconnect.decide(0, "", 7, "desk", true));
        assertEquals(FoldReconnect.Action.LAUNCH, FoldReconnect.decide(0, null, 7, "desk", false));
    }

    @Test public void resumeOnceAndNeverReplaceAnotherAppDuringCleanup() {
        assertEquals(FoldReconnect.Action.RESUME, FoldReconnect.decide(7, "desk", 7, "desk", false));
        assertEquals(FoldReconnect.Action.WAIT, FoldReconnect.decide(7, "desk", 7, "desk", true));
        assertEquals(FoldReconnect.Action.STOP, FoldReconnect.decide(7, "game", 7, "desk", true));
        assertEquals(FoldReconnect.Action.STOP, FoldReconnect.decide(8, null, 7, "desk", false));
    }

    @Test public void onlyRetriesApollosMissingSessionResponse() {
        assertTrue(FoldReconnect.sessionGone(new HostHttpResponseException(503, "No running app to resume")));
        assertFalse(FoldReconnect.sessionGone(new HostHttpResponseException(503, "Host is busy")));
        assertFalse(FoldReconnect.sessionGone(new HostHttpResponseException(470, "No running app to resume")));
        assertFalse(FoldReconnect.sessionGone(new HostHttpResponseException(503, null)));
    }

    @Test public void cannotReplaceAnotherApplicationOrMatchTwoAbsentIds() {
        assertTrue(FoldReconnect.sameApp(8, "desk", 7, "desk"));
        assertTrue(FoldReconnect.sameApp(7, null, 7, null));
        assertFalse(FoldReconnect.sameApp(8, null, 7, null));
        assertFalse(FoldReconnect.sameApp(7, "game", 7, "desk"));
        assertFalse(FoldReconnect.sameApp(0, "", 0, null));
    }
}
