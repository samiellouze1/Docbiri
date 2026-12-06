package com.docbiri.api.reel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.docbiri.api.reel.api.CreateReelJobRequest;
import com.docbiri.api.reel.api.CreateReelJobResponse;
import com.docbiri.api.reel.api.ReelJobResponse;
import com.docbiri.api.reel.api.UploadPlan;
import com.docbiri.api.reel.storage.MediaObjectNotFoundException;
import com.docbiri.api.reel.storage.MediaStorage;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:docbiri;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "docbiri.storage.provider=test",
    "docbiri.upload.max-size-bytes=2048"
})
@AutoConfigureMockMvc
@Import(ReelJobApiIntegrationTest.StorageTestConfiguration.class)
class ReelJobApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StubMediaStorage storage;

    @Autowired
    private ReelJobRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.update("DELETE FROM outbox_events");
        jdbcTemplate.update("DELETE FROM reel_jobs");
        storage.setUploaded(false);
    }

    @Test
    void createsJobDirectUploadPlanAndAtomicallyRecordsAnalysisIntentOnCompletion() throws Exception {
        MvcResult created = createJob();
        String location = created.getResponse().getHeader("Location");
        assertNotNull(location);
        CreateReelJobResponse createdBody = objectMapper.readValue(
                created.getResponse().getContentAsString(),
                CreateReelJobResponse.class);

        assertEquals(ReelJobStatus.UPLOADING, createdBody.job().status());
        UploadPlan upload = createdBody.upload();
        assertEquals("PUT", upload.method());
        assertEquals("storage.test", upload.url().getHost());
        assertEquals("video/mp4", upload.headers().get("Content-Type"));
        assertEquals(0, outboxEventCount());

        storage.setUploaded(true);
        String jobPath = URI.create(location).getPath();
        String completionPath = jobPath + "/source/complete";
        MvcResult completed = mockMvc.perform(post(completionPath))
                .andExpect(status().isAccepted())
                .andReturn();

        ReelJobResponse completedBody = objectMapper.readValue(
                completed.getResponse().getContentAsString(),
                ReelJobResponse.class);
        assertEquals(ReelJobStatus.ANALYZING, completedBody.status());
        assertEquals(1, outboxEventCount());

        MvcResult fetched = mockMvc.perform(get(jobPath))
                .andExpect(status().isOk())
                .andReturn();
        ReelJobResponse fetchedBody = objectMapper.readValue(
                fetched.getResponse().getContentAsString(),
                ReelJobResponse.class);
        assertEquals(ReelJobStatus.ANALYZING, fetchedBody.status());

        mockMvc.perform(post(completionPath)).andExpect(status().isAccepted());
        assertEquals(1, outboxEventCount());
    }

    @Test
    void rejectsCompletionUntilStorageConfirmsTheExpectedObject() throws Exception {
        MvcResult created = createJob();
        String jobPath = URI.create(created.getResponse().getHeader("Location")).getPath();
        String completionPath = jobPath + "/source/complete";

        mockMvc.perform(post(completionPath)).andExpect(status().isConflict());

        MvcResult fetched = mockMvc.perform(get(jobPath))
                .andExpect(status().isOk())
                .andReturn();
        ReelJobResponse fetchedBody = objectMapper.readValue(
                fetched.getResponse().getContentAsString(),
                ReelJobResponse.class);
        assertEquals(ReelJobStatus.UPLOADING, fetchedBody.status());
        assertEquals(0, outboxEventCount());
    }

    @Test
    void rejectsInvalidSourceMetadata() throws Exception {
        CreateReelJobRequest request = new CreateReelJobRequest(
                new CreateReelJobRequest.Source("episode.mp4", "video/mp4", 0));

        mockMvc.perform(post("/api/v1/reel-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reel_jobs",
                Integer.class));
    }

    @Test
    void rejectsUnsupportedMediaTypesAndOversizedSources() throws Exception {
        CreateReelJobRequest unsupportedType = new CreateReelJobRequest(
                new CreateReelJobRequest.Source("episode.txt", "text/plain", 10));
        mockMvc.perform(post("/api/v1/reel-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unsupportedType)))
                .andExpect(status().isUnsupportedMediaType());

        CreateReelJobRequest oversized = new CreateReelJobRequest(
                new CreateReelJobRequest.Source("episode.mp4", "video/mp4", 2049));
        mockMvc.perform(post("/api/v1/reel-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oversized)))
                .andExpect(status().isContentTooLarge());

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reel_jobs",
                Integer.class));
    }

    @Test
    void rollsBackTheStatusTransitionWhenTheOutboxInsertFails() throws Exception {
        MvcResult created = createJob();
        CreateReelJobResponse body = objectMapper.readValue(
                created.getResponse().getContentAsString(),
                CreateReelJobResponse.class);
        UUID jobId = body.job().id();
        jdbcTemplate.update("""
                INSERT INTO outbox_events (
                    id, aggregate_id, event_type, deduplication_key, payload, created_at
                ) VALUES (?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                jobId,
                "TEST_EVENT",
                jobId + ":ANALYZE",
                "{}",
                Instant.now());

        assertThrows(
                DuplicateKeyException.class,
                () -> repository.completeUploadAndRecordAnalysisIntent(jobId, Instant.now()));

        ReelJobResponse fetched = objectMapper.readValue(
                mockMvc.perform(get("/api/v1/reel-jobs/" + jobId))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                ReelJobResponse.class);
        assertEquals(ReelJobStatus.UPLOADING, fetched.status());
        assertEquals(1, outboxEventCount());
    }

    private MvcResult createJob() throws Exception {
        CreateReelJobRequest request = new CreateReelJobRequest(
                new CreateReelJobRequest.Source("episode.mp4", "video/mp4", 1024));
        return mockMvc.perform(post("/api/v1/reel-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private int outboxEventCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_events", Integer.class);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class StorageTestConfiguration {
        @Bean
        StubMediaStorage testMediaStorage() {
            return new StubMediaStorage();
        }
    }

    static class StubMediaStorage implements MediaStorage {
        private final AtomicBoolean uploaded = new AtomicBoolean();

        @Override
        public String providerId() {
            return "test";
        }

        @Override
        public UploadPlan createUploadPlan(String objectKey, String contentType) {
            return new UploadPlan(
                    "PUT",
                    URI.create("https://storage.test/" + objectKey),
                    Map.of("Content-Type", contentType),
                    Instant.parse("2030-01-01T00:00:00Z"));
        }

        @Override
        public void verifyUploadedSource(
                String objectKey,
                String expectedContentType,
                long expectedSizeBytes) {
            if (!uploaded.get()) {
                throw new MediaObjectNotFoundException("Test upload was not marked complete");
            }
        }

        @Override
        public void checkAvailability() {
        }

        void setUploaded(boolean value) {
            uploaded.set(value);
        }
    }
}
