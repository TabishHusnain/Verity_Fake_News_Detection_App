package com.verity.app.domain.model;

public enum SyncState {
    SYNCED,
    PENDING_UPLOAD,
    PENDING_DELETE;

    public static SyncState fromString(String value) {
        if (value == null) return SYNCED;
        for (SyncState s : values()) {
            if (s.name().equalsIgnoreCase(value)) {
                return s;
            }
        }
        return SYNCED;
    }
}
