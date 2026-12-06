package com.docbiri.api.reel;

import java.util.UUID;

public class ReelJobNotFoundException extends RuntimeException {
    public ReelJobNotFoundException(UUID id) {
        super("Reel job %s was not found".formatted(id));
    }
}
