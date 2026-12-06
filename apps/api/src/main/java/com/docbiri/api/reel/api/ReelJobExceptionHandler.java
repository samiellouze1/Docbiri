package com.docbiri.api.reel.api;

import com.docbiri.api.reel.ReelJobNotFoundException;
import com.docbiri.api.reel.storage.MediaObjectMetadataMismatchException;
import com.docbiri.api.reel.storage.MediaObjectNotFoundException;
import com.docbiri.api.reel.storage.MediaObjectSizeMismatchException;
import com.docbiri.api.reel.storage.MediaStorageUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ReelJobExceptionHandler {
    @ExceptionHandler(ReelJobNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(
            ReelJobNotFoundException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "Reel job not found", exception, request);
    }

    @ExceptionHandler(UnsupportedSourceMediaTypeException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedMediaType(
            UnsupportedSourceMediaTypeException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported source media type", exception, request);
    }

    @ExceptionHandler(SourceTooLargeException.class)
    public ResponseEntity<ProblemDetail> handleSourceTooLarge(
            SourceTooLargeException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.CONTENT_TOO_LARGE, "Source video is too large", exception, request);
    }

    @ExceptionHandler({
        MediaObjectNotFoundException.class,
        MediaObjectSizeMismatchException.class,
        MediaObjectMetadataMismatchException.class
    })
    public ResponseEntity<ProblemDetail> handleInvalidUpload(
            RuntimeException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "Source upload is not ready", exception, request);
    }

    @ExceptionHandler(MediaStorageUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleStorageUnavailable(
            MediaStorageUnavailableException exception,
            HttpServletRequest request) {
        return problem(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Media storage is unavailable",
                exception,
                request);
    }

    private ResponseEntity<ProblemDetail> problem(
            HttpStatus status,
            String title,
            RuntimeException exception,
            HttpServletRequest request) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        detail.setTitle(title);
        detail.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(status).body(detail);
    }
}
