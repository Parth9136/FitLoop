# Phase 2 — Guided Camera and Avatar Versions

**Commits:** `camera capture add : phase 2`, `avatar versioning and consent add : phase 2`

## Done

- Live camera preview with pose skeleton overlay and front/side/back guidance.
- Local quality check for lighting and sharpness; no continuous recording or upload.
- Only compressed still JPEG frames are saved, with front required and side/back optional.
- Avatar versions with `isActive`, `consentId`, `createdAt` and activate/delete endpoints.
- Explicit consent records with revoke endpoint and consent history in My Studio.
- Deletion endpoint removes stored photo objects and marks the avatar deleted.

## Status

Complete. Phase 3 will add orders and ReturnGuard.
