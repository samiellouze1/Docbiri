package com.docbiri.api.reel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ReelJobTest {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void followsTheSpeakerReelLifecycle() {
        ReelJob job = ReelJob.create(CREATED_AT);

        job = job.transitionTo(ReelJobStatus.ANALYZING, CREATED_AT.plusSeconds(1));
        job = job.transitionTo(ReelJobStatus.AWAITING_SELECTION, CREATED_AT.plusSeconds(2));
        job = job.transitionTo(ReelJobStatus.ASSEMBLING, CREATED_AT.plusSeconds(3));
        job = job.transitionTo(ReelJobStatus.COMPLETED, CREATED_AT.plusSeconds(4));

        assertEquals(ReelJobStatus.COMPLETED, job.status());
        assertEquals(CREATED_AT, job.createdAt());
        assertEquals(CREATED_AT.plusSeconds(4), job.updatedAt());
    }

    @Test
    void allowsFailureFromAnActiveStage() {
        ReelJob job = ReelJob.create(CREATED_AT)
                .transitionTo(ReelJobStatus.ANALYZING, CREATED_AT.plusSeconds(1));

        ReelJob failed = job.transitionTo(ReelJobStatus.FAILED, CREATED_AT.plusSeconds(2));

        assertEquals(ReelJobStatus.FAILED, failed.status());
    }

    @Test
    void rejectsSkippingStagesAndChangingTerminalStates() {
        ReelJob job = ReelJob.create(CREATED_AT);

        assertThrows(IllegalStateException.class,
                () -> job.transitionTo(ReelJobStatus.ASSEMBLING, CREATED_AT.plusSeconds(1)));

        ReelJob completed = job.transitionTo(ReelJobStatus.ANALYZING, CREATED_AT.plusSeconds(1))
                .transitionTo(ReelJobStatus.AWAITING_SELECTION, CREATED_AT.plusSeconds(2))
                .transitionTo(ReelJobStatus.ASSEMBLING, CREATED_AT.plusSeconds(3))
                .transitionTo(ReelJobStatus.COMPLETED, CREATED_AT.plusSeconds(4));

        assertThrows(IllegalStateException.class,
                () -> completed.transitionTo(ReelJobStatus.FAILED, CREATED_AT.plusSeconds(5)));
    }

    @Test
    void rejectsTransitionsWithAnOlderTimestamp() {
        ReelJob job = ReelJob.create(CREATED_AT);

        assertThrows(IllegalArgumentException.class,
                () -> job.transitionTo(ReelJobStatus.ANALYZING, CREATED_AT.minusSeconds(1)));
    }
}
