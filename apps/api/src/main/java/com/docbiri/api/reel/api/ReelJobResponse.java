package com.docbiri.api.reel.api;

import com.docbiri.api.reel.ReelJob;
import com.docbiri.api.reel.ReelJobStatus;
import java.time.Instant;
import java.util.UUID;

public record ReelJobResponse(
        UUID id,
        ReelJobStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static ReelJobResponse from(ReelJob job) {
        return new ReelJobResponse(
                job.id(),
                job.status(),
                job.createdAt(),
                job.updatedAt());
    }
}
