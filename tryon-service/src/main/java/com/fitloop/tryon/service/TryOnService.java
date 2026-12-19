package com.fitloop.tryon.service;

import com.fitloop.tryon.dto.TryOnDtos.*;
import com.fitloop.tryon.model.JobStatus;
import com.fitloop.tryon.model.TryOnJob;
import com.fitloop.tryon.repository.TryOnJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TryOnService {

    private final TryOnJobRepository repository;
    private final SizeConfidenceService sizeConfidence;
    private final TryOnProcessor processor;
    private final CacheManager cacheManager;

    @Transactional
    public JobResponse createJob(Long userId, CreateJobRequest request) {
        SizeRecommendation recommendation = sizeConfidence.recommend(request.size(), request.fitTendency());

        TryOnJob job = new TryOnJob();
        job.setUserId(userId);
        job.setAvatarId(request.avatarId());
        job.setProductVariantId(request.productVariantId());
        job.setSize(request.size());
        job.setSceneId(request.sceneId());
        job.setColourHex(request.colourHex());
        job.setFitTendency(request.fitTendency());
        job.setRecommendation(recommendation.recommendedSize());
        job.setConfidence(recommendation.confidence());
        job.setReasonsCsv(String.join("|", recommendation.reasons()));
        job.setStatus(JobStatus.PROCESSING);
        TryOnJob saved = repository.save(job);

        String cacheKey = cacheKey(request);
        Cache.ValueWrapper cached = cacheManager.getCache("tryon-previews").get(cacheKey);
        WorkerRenderResponse rendered = cached != null
                ? (WorkerRenderResponse) cached.get()
                : processor.process(saved);

        if (cached == null) {
            cacheManager.getCache("tryon-previews").put(cacheKey, rendered);
        }

        saved.setPreviewUrl(rendered.previewUrl());
        saved.setConfidence(recommendation.confidence());
        saved.setStatus(JobStatus.READY);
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

    private String cacheKey(CreateJobRequest request) {
        return request.avatarId() + ":" + request.productVariantId() + ":" +
                request.size() + ":" + request.sceneId() + ":" + request.colourHex();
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
