package com.docbiri.api.reel.storage;

import com.docbiri.api.reel.api.UploadPlan;

public interface MediaStorage {
    String providerId();

    UploadPlan createUploadPlan(String objectKey, String contentType);

    void verifyUploadedSource(String objectKey, String expectedContentType, long expectedSizeBytes);

    void checkAvailability();
}
