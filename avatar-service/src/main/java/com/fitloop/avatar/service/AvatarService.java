package com.fitloop.avatar.service;

import com.fitloop.avatar.dto.AvatarDtos.AvatarResponse;
import com.fitloop.avatar.dto.AvatarDtos.ConsentRequest;
import com.fitloop.avatar.dto.AvatarDtos.ConsentResponse;
import com.fitloop.avatar.dto.AvatarDtos.PhotoResponse;
import com.fitloop.avatar.model.*;
import com.fitloop.avatar.repository.AvatarRepository;
import com.fitloop.avatar.repository.ConsentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AvatarService {

    private final AvatarRepository avatarRepository;
    private final ConsentRepository consentRepository;
    private final LocalStorageService storage;

    @Transactional
    public ConsentResponse saveConsent(Long userId, ConsentRequest request) {
        Consent consent = new Consent();
        consent.setUserId(userId);
        consent.setStorageConsent(request.storageConsent());
        consent.setTryOnConsent(request.tryOnConsent());
        consent.setSharingConsent(request.sharingConsent());
        Consent saved = consentRepository.save(consent);
        return map(saved);
    }

    @Transactional(readOnly = true)
    public List<ConsentResponse> listConsents(Long userId) {
        return consentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Transactional
    public ConsentResponse revokeConsent(Long userId, Long consentId) {
        Consent consent = consentRepository
                .findByIdAndUserIdAndRevokedAtIsNull(consentId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Active consent not found"));
        consent.setRevokedAt(LocalDateTime.now());
        return map(consentRepository.save(consent));
    }

    @Transactional
    public AvatarResponse createAvatar(Long userId, Long consentId,
                                       MultipartFile front,
                                       MultipartFile side,
                                       MultipartFile back,
                                       Integer poseQualityScore,
                                       Integer heightCm,
                                       Integer weightKg,
                                       String fitPreference) {
        Consent consent = consentRepository
                .findByIdAndUserIdAndRevokedAtIsNull(consentId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Active consent not found"));

        if (!consent.isStorageConsent() || !consent.isTryOnConsent()) {
            throw new IllegalArgumentException("Storage and try-on consent are required");
        }
        if (front == null || front.isEmpty()) {
            throw new IllegalArgumentException("Front photo is required");
        }

        int nextVersion = avatarRepository.findByUserIdAndDeletedFalseOrderByVersionDesc(userId)
                .stream()
                .findFirst()
                .map(a -> a.getVersion() + 1)
                .orElse(1);

        avatarRepository.findByUserIdAndActiveTrueAndDeletedFalse(userId)
                .ifPresent(existing -> {
                    existing.setActive(false);
                    avatarRepository.save(existing);
                });

        Avatar avatar = new Avatar();
        avatar.setUserId(userId);
        avatar.setVersion(nextVersion);
        avatar.setActive(true);
        avatar.setDeleted(false);
        avatar.setConsentId(consent.getId());
        avatar.setHeightCm(heightCm);
        avatar.setWeightKg(weightKg);
        avatar.setFitPreference((fitPreference == null || fitPreference.isBlank()) ? "REGULAR" : fitPreference.trim().toUpperCase());
        Avatar saved = avatarRepository.save(avatar);

        addPhoto(saved, ViewType.FRONT, front, poseQualityScore);
        if (side != null && !side.isEmpty()) {
            addPhoto(saved, ViewType.SIDE, side, poseQualityScore);
        }
        if (back != null && !back.isEmpty()) {
            addPhoto(saved, ViewType.BACK, back, poseQualityScore);
        }

        return map(avatarRepository.save(saved));
    }

    @Transactional(readOnly = true)
    public AvatarResponse getActive(Long userId) {
        return avatarRepository.findByUserIdAndActiveTrueAndDeletedFalse(userId)
                .map(this::map)
                .orElseThrow(() -> new IllegalArgumentException("No active avatar found"));
    }

    @Transactional(readOnly = true)
    public List<AvatarResponse> listVersions(Long userId) {
        return avatarRepository.findByUserIdAndDeletedFalseOrderByVersionDesc(userId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Transactional
    public AvatarResponse activate(Long userId, Long avatarId) {
        Avatar target = avatarRepository.findById(avatarId)
                .filter(a -> a.getUserId().equals(userId) && !a.isDeleted())
                .orElseThrow(() -> new IllegalArgumentException("Avatar not found"));

        avatarRepository.findByUserIdAndActiveTrueAndDeletedFalse(userId)
                .filter(a -> !a.getId().equals(avatarId))
                .ifPresent(existing -> {
                    existing.setActive(false);
                    avatarRepository.save(existing);
                });

        target.setActive(true);
        return map(avatarRepository.save(target));
    }

    @Transactional
    public void deleteAvatar(Long userId, Long avatarId) {
        Avatar avatar = avatarRepository.findById(avatarId)
                .filter(a -> a.getUserId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Avatar not found"));
        avatar.getPhotos().forEach(p -> storage.delete(p.getObjectKey()));
        avatar.setDeleted(true);
        avatar.setActive(false);
        avatarRepository.save(avatar);
    }

    @Transactional(readOnly = true)
    public byte[] readPhoto(Long userId, Long avatarId, ViewType view) {
        Avatar avatar = avatarRepository.findById(avatarId)
                .filter(a -> a.getUserId().equals(userId) && !a.isDeleted())
                .orElseThrow(() -> new IllegalArgumentException("Avatar not found"));
        return avatar.getPhotos().stream()
                .filter(p -> p.getViewType() == view)
                .findFirst()
                .map(p -> storage.read(p.getObjectKey()))
                .orElseThrow(() -> new IllegalArgumentException("Photo not found"));
    }

    private void addPhoto(Avatar avatar, ViewType view, MultipartFile file, Integer score) {
        AvatarPhoto photo = new AvatarPhoto();
        photo.setAvatar(avatar);
        photo.setViewType(view);
        photo.setPoseQualityScore(score);
        photo.setObjectKey(storage.save(avatar.getUserId(), avatar.getId(), view.name(), file));
        avatar.getPhotos().add(photo);
    }

    private ConsentResponse map(Consent consent) {
        return new ConsentResponse(
                consent.getId(),
                consent.isStorageConsent(),
                consent.isTryOnConsent(),
                consent.isSharingConsent(),
                consent.getCreatedAt(),
                consent.getRevokedAt()
        );
    }

    private AvatarResponse map(Avatar avatar) {
        List<PhotoResponse> photos = new ArrayList<>();
        for (AvatarPhoto photo : avatar.getPhotos()) {
            photos.add(new PhotoResponse(
                    photo.getId(),
                    photo.getViewType(),
                    photo.getPoseQualityScore(),
                    "/api/avatars/" + avatar.getId() + "/photos/" + photo.getViewType()
            ));
        }
        return new AvatarResponse(avatar.getId(), avatar.getUserId(), avatar.getVersion(),
                avatar.isActive(), avatar.getConsentId(), avatar.getHeightCm(), avatar.getWeightKg(), avatar.getFitPreference(),
                photos, avatar.getCreatedAt());
    }
}
