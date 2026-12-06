package com.docbiri.api.reel.api;

public class SourceTooLargeException extends RuntimeException {
    public SourceTooLargeException(long maxSizeBytes) {
        super("Source exceeds the configured maximum size of %d bytes".formatted(maxSizeBytes));
    }
}
