package com.fitloop.tryon.controller;

import com.fitloop.tryon.dto.TryOnDtos.CreateJobRequest;
import com.fitloop.tryon.dto.TryOnDtos.JobResponse;
import com.fitloop.tryon.dto.TryOnDtos.SessionSummary;
import com.fitloop.tryon.dto.TryOnDtos.SizeRecommendation;
import com.fitloop.tryon.service.SizeConfidenceService;
import com.fitloop.tryon.service.TryOnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tryon")
@RequiredArgsConstructor
public class TryOnController {

    private final TryOnService tryOnService;
    private final SizeConfidenceService sizeConfidence;

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse create(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @Valid @RequestBody CreateJobRequest request) {
        return tryOnService.createJob(userId, request);
    }

    @GetMapping("/jobs/{jobId}")
    public JobResponse get(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long jobId) {
        return tryOnService.getJob(userId, jobId);
    }

    @GetMapping("/sessions/{sessionId}/summary")
    public SessionSummary summary(@PathVariable Long sessionId) {
        return tryOnService.summary(sessionId);
    }

    @GetMapping("/size-recommendation")
    public SizeRecommendation recommend(
            @RequestParam String size,
            @RequestParam(defaultValue = "TRUE_TO_SIZE") String fitTendency) {
        return sizeConfidence.recommend(size, fitTendency);
    }
}
