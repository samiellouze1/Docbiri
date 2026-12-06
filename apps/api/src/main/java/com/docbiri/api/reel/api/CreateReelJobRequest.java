package com.docbiri.api.reel.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateReelJobRequest(@NotNull @Valid Source source) {
    public record Source(
            @NotBlank @Size(max = 512) String fileName,
            @NotBlank @Size(max = 255) String contentType,
            @Positive long sizeBytes) {
    }
}
