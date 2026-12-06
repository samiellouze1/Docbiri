package com.docbiri.api.reel.api;

public record CreateReelJobResponse(
        ReelJobResponse job,
        UploadPlan upload) {
}
