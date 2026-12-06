package com.docbiri.api.reel;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StoredReelJob(
        ReelJob job,
        String sourceFileName,
        String sourceContentType,
        long sourceSizeBytes,
        String storageProvider,
        String sourceObjectKey) {

    public StoredReelJob {
        Objects.requireNonNull(job, "job must not be null");
        Objects.requireNonNull(sourceFileName, "sourceFileName must not be null");
        Objects.requireNonNull(sourceContentType, "sourceContentType must not be null");
        Objects.requireNonNull(storageProvider, "storageProvider must not be null");
        Objects.requireNonNull(sourceObjectKey, "sourceObjectKey must not be null");
        if (sourceSizeBytes < 1) {
            throw new IllegalArgumentException("sourceSizeBytes must be positive");
        }
    }

    public StoredReelJob transitionTo(ReelJobStatus status, Instant at) {
        return new StoredReelJob(
                job.transitionTo(status, at),
                sourceFileName,
                sourceContentType,
                sourceSizeBytes,
                storageProvider,
                sourceObjectKey);
    }

    public UUID id() {
        return job.id();
    }
}
