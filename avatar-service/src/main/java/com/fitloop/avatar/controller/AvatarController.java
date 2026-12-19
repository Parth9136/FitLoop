package com.fitloop.avatar.controller;

import com.fitloop.avatar.dto.AvatarDtos.AvatarResponse;
import com.fitloop.avatar.dto.AvatarDtos.ConsentRequest;
import com.fitloop.avatar.dto.AvatarDtos.ConsentResponse;
import com.fitloop.avatar.model.ViewType;
import com.fitloop.avatar.service.AvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/avatars")
@RequiredArgsConstructor
public class AvatarController {

    private final AvatarService avatarService;

    @PostMapping("/consents")
    @ResponseStatus(HttpStatus.CREATED)
    public ConsentResponse saveConsent(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @RequestBody ConsentRequest request) {
        return avatarService.saveConsent(userId, request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AvatarResponse createAvatar(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @RequestParam Long consentId,
            @RequestParam("front") MultipartFile front,
            @RequestHeader(value = "X-Pose-Quality", defaultValue = "80") Integer poseQuality,
            @RequestPart(value = "side", required = false) MultipartFile side,
            @RequestPart(value = "back", required = false) MultipartFile back) {
        return avatarService.createAvatar(userId, consentId, front, side, back, poseQuality);
    }

    @GetMapping("/active")
    public AvatarResponse active(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return avatarService.getActive(userId);
    }

    @GetMapping("/{avatarId}/photos/{view}")
    public ResponseEntity<byte[]> photo(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long avatarId,
            @PathVariable ViewType view) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(avatarService.readPhoto(userId, avatarId, view));
    }
}
