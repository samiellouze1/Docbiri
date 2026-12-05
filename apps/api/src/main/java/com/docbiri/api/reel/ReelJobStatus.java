package com.docbiri.api.reel;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum ReelJobStatus {
    UPLOADING,
    ANALYZING,
    AWAITING_SELECTION,
    ASSEMBLING,
    COMPLETED,
    FAILED;

    public boolean canTransitionTo(ReelJobStatus next) {
        return ALLOWED_TRANSITIONS.get(this).contains(next);
    }

    private static final Map<ReelJobStatus, Set<ReelJobStatus>> ALLOWED_TRANSITIONS =
            Map.of(
                    UPLOADING, EnumSet.of(ANALYZING, FAILED),
                    ANALYZING, EnumSet.of(AWAITING_SELECTION, FAILED),
                    AWAITING_SELECTION, EnumSet.of(ASSEMBLING, FAILED),
                    ASSEMBLING, EnumSet.of(COMPLETED, FAILED),
                    COMPLETED, EnumSet.noneOf(ReelJobStatus.class),
                    FAILED, EnumSet.noneOf(ReelJobStatus.class));
}
