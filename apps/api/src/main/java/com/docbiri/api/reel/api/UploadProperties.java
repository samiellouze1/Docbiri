package com.docbiri.api.reel.api;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "docbiri.upload")
public record UploadProperties(@Positive long maxSizeBytes) {
}
