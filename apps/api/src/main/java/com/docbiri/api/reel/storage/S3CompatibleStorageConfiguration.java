package com.docbiri.api.reel.storage;

import java.net.URI;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MediaStorageProperties.class)
@ConditionalOnProperty(prefix = "docbiri.storage", name = "provider", havingValue = "s3-compatible")
public class S3CompatibleStorageConfiguration {
    @Bean(destroyMethod = "close")
    S3Client mediaS3Client(MediaStorageProperties properties) {
        return S3Client.builder()
                .endpointOverride(properties.serviceEndpoint())
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    @Bean(destroyMethod = "close")
    S3Presigner mediaS3Presigner(MediaStorageProperties properties) {
        URI publicEndpoint = properties.endpoint();
        return S3Presigner.builder()
                .endpointOverride(publicEndpoint)
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }

    @Bean
    S3CompatibleMediaStorage s3CompatibleMediaStorage(
            S3Client mediaS3Client,
            S3Presigner mediaS3Presigner,
            MediaStorageProperties properties) {
        return new S3CompatibleMediaStorage(mediaS3Client, mediaS3Presigner, properties);
    }

    @Bean
    ApplicationRunner verifyObjectStorage(S3CompatibleMediaStorage storage) {
        return args -> storage.checkAvailability();
    }

    private StaticCredentialsProvider credentials(MediaStorageProperties properties) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(
                properties.accessKey(),
                properties.secretKey()));
    }
}
