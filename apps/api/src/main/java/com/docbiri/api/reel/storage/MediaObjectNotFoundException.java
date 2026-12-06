package com.docbiri.api.reel.storage;

public class MediaObjectNotFoundException extends RuntimeException {
    public MediaObjectNotFoundException(String message) {
        super(message);
    }
}
