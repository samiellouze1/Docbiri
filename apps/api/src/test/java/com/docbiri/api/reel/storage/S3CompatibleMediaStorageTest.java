package com.docbiri.api.reel.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.docbiri.api.reel.api.UploadPlan;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

class S3CompatibleMediaStorageTest {
    @Test
    void createsDirectSignedUploadInstructionsForTheStorageEndpoint() {
        MediaStorageProperties properties = new MediaStorageProperties(
                "s3-compatible",
                URI.create("http://storage.test:9000"),
                URI.create("http://storage.test:9000"),
                "us-east-1",
                "docbiri-media",
                "test-access",
                "test-secret",
                Duration.ofMinutes(15),
                List.of("http://localhost:4200"));
        S3Presigner presigner = S3Presigner.builder()
                .endpointOverride(properties.endpoint())
                .region(Region.of(properties.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();

        try (presigner) {
            S3CompatibleMediaStorage storage =
                    new S3CompatibleMediaStorage(mock(S3Client.class), presigner, properties);

            UploadPlan plan = storage.createUploadPlan("job-id/source", "video/mp4");

            assertEquals("PUT", plan.method());
            assertEquals("storage.test", plan.url().getHost());
            assertEquals("/docbiri-media/job-id/source", plan.url().getPath());
            assertTrue(plan.url().getQuery().contains("X-Amz-Signature="));
            assertEquals("video/mp4", plan.headers().get("Content-Type"));
            assertTrue(plan.expiresAt().isAfter(java.time.Instant.now()));
        }
    }
}
