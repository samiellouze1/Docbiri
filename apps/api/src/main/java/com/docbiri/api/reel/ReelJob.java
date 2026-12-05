package com.docbiri.api.reel;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ReelJob(
        UUID id,
        ReelJobStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public ReelJob {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("updatedAt must not be before createdAt");
        }
    }

    public static ReelJob create(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new ReelJob(UUID.randomUUID(), ReelJobStatus.UPLOADING, now, now);
    }

    public ReelJob transitionTo(ReelJobStatus next, Instant at) {
        Objects.requireNonNull(next, "next must not be null");
        Objects.requireNonNull(at, "at must not be null");
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException("Cannot transition reel job from " + status + " to " + next);
        }
        if (at.isBefore(updatedAt)) {
            throw new IllegalArgumentException("transition time must not be before updatedAt");
        }
        return new ReelJob(id, next, createdAt, at);
    }
}
