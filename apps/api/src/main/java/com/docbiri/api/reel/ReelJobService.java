package com.docbiri.api.reel;

import com.docbiri.api.reel.api.CreateReelJobRequest;
import com.docbiri.api.reel.api.CreateReelJobResponse;
import com.docbiri.api.reel.api.ReelJobResponse;
import com.docbiri.api.reel.api.SourceTooLargeException;
import com.docbiri.api.reel.api.UnsupportedSourceMediaTypeException;
import com.docbiri.api.reel.api.UploadProperties;
import com.docbiri.api.reel.api.UploadPlan;
import com.docbiri.api.reel.storage.MediaStorage;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ReelJobService {
    private static final Set<String> SUPPORTED_SOURCE_TYPES = Set.of("video/mp4", "video/quicktime");

    private final ReelJobRepository repository;
    private final MediaStorage storage;
    private final Clock clock;
    private final UploadProperties uploadProperties;

    public ReelJobService(
            ReelJobRepository repository,
            MediaStorage storage,
            Clock clock,
            UploadProperties uploadProperties) {
        this.repository = repository;
        this.storage = storage;
        this.clock = clock;
        this.uploadProperties = uploadProperties;
    }

    public CreateReelJobResponse create(CreateReelJobRequest.Source source) {
        if (!SUPPORTED_SOURCE_TYPES.contains(source.contentType())) {
            throw new UnsupportedSourceMediaTypeException(source.contentType());
        }
        if (source.sizeBytes() > uploadProperties.maxSizeBytes()) {
            throw new SourceTooLargeException(uploadProperties.maxSizeBytes());
        }

        Instant now = clock.instant();
        ReelJob job = ReelJob.create(now);
        String sourceObjectKey = job.id() + "/source";
        UploadPlan uploadPlan = storage.createUploadPlan(sourceObjectKey, source.contentType());
        StoredReelJob storedJob = new StoredReelJob(
                job,
                source.fileName(),
                source.contentType(),
                source.sizeBytes(),
                storage.providerId(),
                sourceObjectKey);
        repository.create(storedJob);
        return new CreateReelJobResponse(ReelJobResponse.from(job), uploadPlan);
    }

    public ReelJobResponse get(UUID id) {
        return repository.findById(id)
                .map(StoredReelJob::job)
                .map(ReelJobResponse::from)
                .orElseThrow(() -> new ReelJobNotFoundException(id));
    }

    public ReelJobResponse completeUpload(UUID id) {
        StoredReelJob storedJob = repository.findById(id)
                .orElseThrow(() -> new ReelJobNotFoundException(id));
        if (storedJob.job().status() != ReelJobStatus.UPLOADING) {
            return ReelJobResponse.from(storedJob.job());
        }

        storage.verifyUploadedSource(
                storedJob.sourceObjectKey(),
                storedJob.sourceContentType(),
                storedJob.sourceSizeBytes());
        ReelJob updatedJob = repository.completeUploadAndRecordAnalysisIntent(id, clock.instant());
        return ReelJobResponse.from(updatedJob);
    }
}
