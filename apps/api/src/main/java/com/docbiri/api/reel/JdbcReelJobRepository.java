package com.docbiri.api.reel;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcReelJobRepository implements ReelJobRepository {
    private static final RowMapper<StoredReelJob> ROW_MAPPER = JdbcReelJobRepository::mapRow;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcReelJobRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void create(StoredReelJob storedJob) {
        ReelJob job = storedJob.job();
        jdbcTemplate.update("""
                INSERT INTO reel_jobs (
                    id, status, created_at, updated_at, source_file_name,
                    source_content_type, source_size_bytes, storage_provider, source_object_key
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                job.id(),
                job.status().name(),
                job.createdAt(),
                job.updatedAt(),
                storedJob.sourceFileName(),
                storedJob.sourceContentType(),
                storedJob.sourceSizeBytes(),
                storedJob.storageProvider(),
                storedJob.sourceObjectKey());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoredReelJob> findById(UUID id) {
        return jdbcTemplate.query("""
                        SELECT id, status, created_at, updated_at, source_file_name,
                               source_content_type, source_size_bytes, storage_provider, source_object_key
                        FROM reel_jobs
                        WHERE id = ?
                        """,
                        ROW_MAPPER,
                        id)
                .stream()
                .findFirst();
    }

    @Override
    @Transactional
    public ReelJob completeUploadAndRecordAnalysisIntent(UUID id, Instant at) {
        StoredReelJob current = findById(id)
                .orElseThrow(() -> new ReelJobNotFoundException(id));
        if (current.job().status() != ReelJobStatus.UPLOADING) {
            return current.job();
        }

        StoredReelJob analyzing = current.transitionTo(ReelJobStatus.ANALYZING, at);
        int updated = jdbcTemplate.update("""
                UPDATE reel_jobs
                SET status = ?, updated_at = ?
                WHERE id = ? AND status = ?
                """,
                analyzing.job().status().name(),
                analyzing.job().updatedAt(),
                id,
                ReelJobStatus.UPLOADING.name());
        if (updated == 0) {
            return findById(id)
                    .orElseThrow(() -> new ReelJobNotFoundException(id))
                    .job();
        }

        insertAnalysisOutboxEvent(analyzing, at);
        return analyzing.job();
    }

    private void insertAnalysisOutboxEvent(StoredReelJob job, Instant at) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(Map.of(
                    "jobId", job.id(),
                    "stage", "ANALYZE",
                    "storageProvider", job.storageProvider(),
                    "sourceObjectKey", job.sourceObjectKey()));
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize analysis outbox event", exception);
        }

        jdbcTemplate.update("""
                INSERT INTO outbox_events (
                    id, aggregate_id, event_type, deduplication_key, payload, created_at
                ) VALUES (?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                job.id(),
                "REEL_ANALYSIS_REQUESTED",
                job.id() + ":ANALYZE",
                payload,
                at);
    }

    private static StoredReelJob mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        ReelJob job = new ReelJob(
                resultSet.getObject("id", UUID.class),
                ReelJobStatus.valueOf(resultSet.getString("status")),
                toInstant(resultSet.getObject("created_at", OffsetDateTime.class)),
                toInstant(resultSet.getObject("updated_at", OffsetDateTime.class)));
        return new StoredReelJob(
                job,
                resultSet.getString("source_file_name"),
                resultSet.getString("source_content_type"),
                resultSet.getLong("source_size_bytes"),
                resultSet.getString("storage_provider"),
                resultSet.getString("source_object_key"));
    }

    private static Instant toInstant(OffsetDateTime dateTime) {
        return dateTime.toInstant();
    }
}
