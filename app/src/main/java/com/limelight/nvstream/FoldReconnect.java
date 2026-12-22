package com.limelight.nvstream;

import com.limelight.nvstream.http.HostHttpResponseException;

/** A panel change may reconnect the same app, but must never terminate a different session. */
final class FoldReconnect {
    private FoldReconnect() {}

    enum Action { WAIT, RESUME, LAUNCH, STOP }

    static Action decide(int currentId, String currentUuid, int requestedId, String requestedUuid,
                         boolean resumeFailed) {
        if (currentId == 0 && (currentUuid == null || currentUuid.isEmpty())) {
            return Action.LAUNCH;
        }
        if (!sameApp(currentId, currentUuid, requestedId, requestedUuid)) {
            return Action.STOP;
        }
        // During teardown the old UUID outlives the running app ID. A 503 can also
        // mean teardown started after the last serverinfo response.
        return currentId == 0 || resumeFailed ? Action.WAIT : Action.RESUME;
    }

    static boolean sameApp(int currentId, String currentUuid, int requestedId, String requestedUuid) {
        if (currentUuid != null && !currentUuid.isEmpty() &&
                requestedUuid != null && !requestedUuid.isEmpty()) {
            return currentUuid.equals(requestedUuid);
        }
        return currentId > 0 && currentId == requestedId;
    }

    static boolean sessionGone(HostHttpResponseException error) {
        return error.getErrorCode() == 503 &&
                "No running app to resume".equals(error.getErrorMessage());
    }
}
