package com.docbiri.api.reel;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ReelJobRepository {
    void create(StoredReelJob job);

    Optional<StoredReelJob> findById(UUID id);

    ReelJob completeUploadAndRecordAnalysisIntent(UUID id, Instant at);
}
