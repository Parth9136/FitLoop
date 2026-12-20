package com.fitloop.tryon.dto;

import com.fitloop.tryon.model.JobStatus;

import java.time.LocalDateTime;
import java.util.List;

public final class TryOnDtos {

    private TryOnDtos() {
    }

    public record CreateJobRequest(
            Long avatarId,
            Long productVariantId,
            String size,
            String sceneId,
            String colourHex,
            String fitTendency,
            String garmentImageUrl,
            String productCategory,
            String productName,
            Integer userHeightCm
    ) {
    }

    public record JobResponse(
            Long id,
            Long userId,
            Long avatarId,
            Long productVariantId,
            String size,
            String sceneId,
            JobStatus status,
            String previewUrl,
            Double confidence,
            String recommendation,
            List<String> reasons,
            String errorMessage,
            LocalDateTime createdAt
    ) {
    }

    public record SizeRecommendation(
            String requestedSize,
            String recommendedSize,
            double confidence,
            List<String> reasons
    ) {
    }

    public record SessionSummary(
            Long sessionId,
            Long productVariantId,
            List<String> sizesTried,
            List<String> scenesTried,
            String recommendedSize,
            String selectedSize,
            int previewsGenerated
    ) {
    }

    public record WorkerRenderRequest(
            Long jobId,
            Long avatarId,
            String avatarPhotoUrl,
            String colourHex,
            String size,
            String sceneId
    ) {
    }

    public record WorkerRenderResponse(
            String previewUrl,
            double confidence
    ) {
    }
}
