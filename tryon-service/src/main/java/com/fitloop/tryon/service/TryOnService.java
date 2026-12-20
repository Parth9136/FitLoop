package com.fitloop.tryon.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitloop.tryon.dto.TryOnDtos.*;
import com.fitloop.tryon.model.JobStatus;
import com.fitloop.tryon.model.OutboxEvent;
import com.fitloop.tryon.model.TryOnJob;
import com.fitloop.tryon.repository.OutboxEventRepository;
import com.fitloop.tryon.repository.TryOnJobRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TryOnService {

    private static final Logger log = LoggerFactory.getLogger(TryOnService.class);

    private final TryOnJobRepository repository;
    private final OutboxEventRepository outboxRepository;
    private final SizeConfidenceService sizeConfidence;
    private final TryOnProcessor processor;
    private final MockTryOnProcessor mockProcessor;
    private final CacheManager cacheManager;
    private final ObjectMapper objectMapper;

    @Value("${fitloop.kafka.tryon-requested-topic:tryon.requested}")
    private String tryonRequestedTopic;

    @Transactional
    public JobResponse createJob(Long userId, CreateJobRequest request) {
        if (request.avatarId() == null) throw new IllegalArgumentException("Avatar is required. Please save your photo first.");
        if (request.productVariantId() == null) throw new IllegalArgumentException("Product variant is required.");
        SizeRecommendation recommendation = sizeConfidence.recommend(request.size(), request.fitTendency());

        TryOnJob job = new TryOnJob();
        job.setUserId(userId);
        job.setAvatarId(request.avatarId());
        job.setProductVariantId(request.productVariantId());
        job.setSize(request.size());
        job.setSceneId(request.sceneId() == null || request.sceneId().isBlank() ? "studio" : request.sceneId());
        job.setColourHex(request.colourHex());
        job.setFitTendency(request.fitTendency());
        job.setGarmentImageUrl(request.garmentImageUrl());
        job.setProductCategory(request.productCategory());
        job.setProductName(request.productName());
        job.setUserHeightCm(request.userHeightCm());
        job.setRecommendation(recommendation.recommendedSize());
        job.setConfidence(recommendation.confidence());
        job.setReasonsCsv(String.join("|", recommendation.reasons()));
        job.setStatus(JobStatus.PROCESSING);
        TryOnJob saved = repository.saveAndFlush(job);
        saveOutboxEvent(saved);

        String cacheKey = cacheKey(request);
        Cache cache = cacheManager.getCache("tryon-previews");
        Cache.ValueWrapper cached = cache != null ? cache.get(cacheKey) : null;
        WorkerRenderResponse rendered;
        String providerError = null;
        if (cached != null && cached.get() instanceof WorkerRenderResponse cachedResponse) {
            rendered = cachedResponse;
        } else {
            try {
                rendered = processor.process(saved);
            } catch (Exception ex) {
                providerError = ex.getMessage();
                log.warn("Primary try-on processor failed for job {}. Falling back to mock preview. Cause: {}", saved.getId(), ex.toString());
                rendered = mockProcessor.process(saved);
            }
            if (cache != null) {
                cache.put(cacheKey, rendered);
            }
        }

        saved.setPreviewUrl(rendered.previewUrl());
        // Use the same size-chart confidence for the pre-check and the result so the number does not jump.
        saved.setConfidence(recommendation.confidence());
        saved.setStatus(JobStatus.READY);
        saved.setErrorMessage(providerError == null ? null : ("AI provider unavailable: " + providerError));
        return map(repository.save(saved));
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(Long userId, Long jobId) {
        return repository.findById(jobId)
                .filter(j -> j.getUserId().equals(userId))
                .map(this::map)
                .orElseThrow(() -> new IllegalArgumentException("Try-on job not found"));
    }

    @Transactional(readOnly = true)
    public SessionSummary summary(Long sessionId) {
        TryOnJob job = repository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Try-on session not found"));
        List<TryOnJob> sameUserVariant = repository.findByUserIdOrderByCreatedAtDesc(job.getUserId())
                .stream()
                .filter(j -> j.getProductVariantId().equals(job.getProductVariantId()))
                .toList();

        return new SessionSummary(
                job.getId(),
                job.getProductVariantId(),
                sameUserVariant.stream().map(TryOnJob::getSize).distinct().toList(),
                sameUserVariant.stream().map(TryOnJob::getSceneId).distinct().toList(),
                job.getRecommendation(),
                job.getSize(),
                sameUserVariant.size()
        );
    }

    private void saveOutboxEvent(TryOnJob job) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventId", UUID.randomUUID().toString());
        payload.put("eventType", "TryOnRequested");
        payload.put("jobId", job.getId());
        payload.put("userId", job.getUserId());
        payload.put("avatarId", job.getAvatarId());
        payload.put("productVariantId", job.getProductVariantId());
        payload.put("size", job.getSize());
        payload.put("sceneId", job.getSceneId());
        payload.put("colourHex", job.getColourHex());
        payload.put("createdAt", String.valueOf(job.getCreatedAt()));

        OutboxEvent event = new OutboxEvent();
        event.setAggregateType("TryOnJob");
        event.setAggregateId(String.valueOf(job.getId()));
        event.setTopic(tryonRequestedTopic);
        event.setEventType("TryOnRequested");
        try {
            event.setPayload(objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize TryOnRequested event", ex);
        }
        outboxRepository.save(event);
    }

    private String cacheKey(CreateJobRequest request) {
        return request.avatarId() + ":" + request.productVariantId() + ":" +
                request.size() + ":" + (request.sceneId() == null ? "studio" : request.sceneId()) + ":" + request.colourHex();
    }

    private JobResponse map(TryOnJob job) {
        List<String> reasons = job.getReasonsCsv() == null
                ? List.of()
                : Arrays.stream(job.getReasonsCsv().split("\\|")).filter(s -> !s.isBlank()).toList();
        return new JobResponse(
                job.getId(), job.getUserId(), job.getAvatarId(), job.getProductVariantId(),
                job.getSize(), job.getSceneId(), job.getStatus(), job.getPreviewUrl(),
                job.getConfidence(), job.getRecommendation(), reasons, job.getErrorMessage(),
                job.getCreatedAt()
        );
    }
}
