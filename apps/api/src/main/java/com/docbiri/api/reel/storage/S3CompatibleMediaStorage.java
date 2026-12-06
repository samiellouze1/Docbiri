package com.docbiri.api.reel.storage;

import com.docbiri.api.reel.api.UploadPlan;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CORSConfiguration;
import software.amazon.awssdk.services.s3.model.CORSRule;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutBucketCorsRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

public class S3CompatibleMediaStorage implements MediaStorage {
    private static final String PROVIDER_ID = "s3-compatible";

    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final MediaStorageProperties properties;

    public S3CompatibleMediaStorage(
            S3Client s3Client,
            S3Presigner presigner,
            MediaStorageProperties properties) {
        this.s3Client = s3Client;
        this.presigner = presigner;
        this.properties = properties;
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    public UploadPlan createUploadPlan(String objectKey, String contentType) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(objectKey)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(properties.uploadUrlTtl())
                .putObjectRequest(putObjectRequest)
                .build();

        PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
        URI url = URI.create(presigned.url().toExternalForm());
        return new UploadPlan(
                "PUT",
                url,
                Map.of("Content-Type", contentType),
                Instant.now().plus(properties.uploadUrlTtl()));
    }

    @Override
    public void verifyUploadedSource(
            String objectKey,
            String expectedContentType,
            long expectedSizeBytes) {
        try {
            var metadata = s3Client.headObject(HeadObjectRequest.builder()
                            .bucket(properties.bucket())
                            .key(objectKey)
                            .build());
            if (metadata.contentLength() != expectedSizeBytes) {
                throw new MediaObjectSizeMismatchException(
                        "Uploaded source size does not match the declared size");
            }
            if (!expectedContentType.equals(metadata.contentType())) {
                throw new MediaObjectMetadataMismatchException(
                        "Uploaded source media type does not match the declared media type");
            }
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) {
                throw new MediaObjectNotFoundException("Uploaded source was not found");
            }
            throw new MediaStorageUnavailableException(
                    "Could not verify the uploaded source", exception);
        } catch (SdkClientException exception) {
            throw new MediaStorageUnavailableException(
                    "Could not verify the uploaded source", exception);
        }
    }

    @Override
    public void checkAvailability() {
        try {
            ensureBucketExists();
            configureCors();
        } catch (S3Exception | SdkClientException exception) {
            throw new MediaStorageUnavailableException(
                    "Configured object storage is unavailable or not writable", exception);
        }
    }

    private void ensureBucketExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(properties.bucket()).build());
        } catch (NoSuchBucketException exception) {
            createBucket();
        } catch (S3Exception exception) {
            if (exception.statusCode() != 404) {
                throw exception;
            }
            createBucket();
        }
    }

    private void createBucket() {
        try {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(properties.bucket()).build());
        } catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException ignored) {
            // Another application instance created the configured bucket during startup.
        }
    }

    private void configureCors() {
        CORSRule corsRule = CORSRule.builder()
                .allowedOrigins(properties.corsAllowedOrigins())
                .allowedMethods("PUT", "GET", "HEAD")
                .allowedHeaders("*")
                .exposeHeaders("ETag")
                .maxAgeSeconds(3600)
                .build();
        s3Client.putBucketCors(PutBucketCorsRequest.builder()
                .bucket(properties.bucket())
                .corsConfiguration(CORSConfiguration.builder()
                        .corsRules(List.of(corsRule))
                        .build())
                .build());
    }
}
