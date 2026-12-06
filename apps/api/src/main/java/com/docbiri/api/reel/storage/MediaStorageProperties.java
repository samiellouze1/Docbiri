package com.docbiri.api.reel.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "docbiri.storage")
public record MediaStorageProperties(
        @NotBlank String provider,
        @NotNull URI endpoint,
        @NotNull URI serviceEndpoint,
        @NotBlank String region,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        @NotNull Duration uploadUrlTtl,
        @NotEmpty List<@NotBlank String> corsAllowedOrigins) {

    public MediaStorageProperties {
        validateEndpoint(endpoint, "endpoint");
        validateEndpoint(serviceEndpoint, "serviceEndpoint");
        if (uploadUrlTtl != null
                && (uploadUrlTtl.isZero()
                        || uploadUrlTtl.isNegative()
                        || uploadUrlTtl.compareTo(Duration.ofDays(7)) > 0)) {
            throw new IllegalArgumentException("uploadUrlTtl must be greater than zero and at most seven days");
        }
    }

    private static void validateEndpoint(URI endpoint, String propertyName) {
        if (endpoint != null
                && (!endpoint.isAbsolute()
                        || endpoint.getHost() == null
                        || !("http".equalsIgnoreCase(endpoint.getScheme())
                                || "https".equalsIgnoreCase(endpoint.getScheme())))) {
            throw new IllegalArgumentException(propertyName + " must be an absolute HTTP or HTTPS URL");
        }
    }
}
