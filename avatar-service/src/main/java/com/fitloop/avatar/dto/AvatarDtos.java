package com.fitloop.avatar.dto;

import com.fitloop.avatar.model.ViewType;

import java.time.LocalDateTime;
import java.util.List;

public final class AvatarDtos {

    private AvatarDtos() {
    }

    public record ConsentRequest(
            boolean storageConsent,
            boolean tryOnConsent,
            boolean sharingConsent
    ) {
    }

    public record ConsentResponse(
            Long id,
            boolean storageConsent,
            boolean tryOnConsent,
            boolean sharingConsent,
            LocalDateTime createdAt,
            LocalDateTime revokedAt
    ) {
    }

    public record AvatarResponse(
            Long id,
            Long userId,
            int version,
            boolean active,
            Long consentId,
            List<PhotoResponse> photos,
            LocalDateTime createdAt
    ) {
    }

    public record PhotoResponse(
            Long id,
            ViewType viewType,
            Integer poseQualityScore,
            String url
    ) {
    }
}
