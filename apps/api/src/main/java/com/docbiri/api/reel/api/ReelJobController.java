package com.docbiri.api.reel.api;

import com.docbiri.api.reel.ReelJobService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reel-jobs")
public class ReelJobController {
    private final ReelJobService service;

    public ReelJobController(ReelJobService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CreateReelJobResponse> create(
            @Valid @RequestBody CreateReelJobRequest request) {
        CreateReelJobResponse response = service.create(request.source());
        URI location = URI.create("/api/v1/reel-jobs/" + response.job().id());
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{jobId}")
    public ReelJobResponse get(@PathVariable UUID jobId) {
        return service.get(jobId);
    }

    @PostMapping("/{jobId}/source/complete")
    public ResponseEntity<ReelJobResponse> completeUpload(@PathVariable UUID jobId) {
        return ResponseEntity.accepted().body(service.completeUpload(jobId));
    }
}
