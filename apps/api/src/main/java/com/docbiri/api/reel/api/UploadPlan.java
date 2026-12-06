package com.docbiri.api.reel.api;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

public record UploadPlan(
        String method,
        URI url,
        Map<String, String> headers,
        Instant expiresAt) {
}
