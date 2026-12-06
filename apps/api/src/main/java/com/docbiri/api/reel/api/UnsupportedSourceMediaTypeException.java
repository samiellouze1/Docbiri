package com.docbiri.api.reel.api;

public class UnsupportedSourceMediaTypeException extends RuntimeException {
    public UnsupportedSourceMediaTypeException(String contentType) {
        super("Unsupported source media type: " + contentType);
    }
}
