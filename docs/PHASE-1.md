# Phase 1 — Core Try-On

**Commits:** `project scaffold add : phase 1`, `spring services add : phase 1`, `frontend add : phase 1`, `kafka add : phase 1`

## Done

- API gateway with JWT validation and dev fallback.
- Auth service with register/login and JWT issue.
- Catalogue service with products, variants, colour hex, size charts and seeded garments.
- Avatar service with single-photo upload, consent, encrypted-at-rest placeholder storage.
- Try-on service with job API, size confidence, provider abstraction and Redis cache fallback.
- Stylish React frontend with catalogue, product detail, avatar upload and try-on polling.
- Kafka outbox in try-on service: every `TryOnRequested` event is stored in the same DB transaction as the job.
- `KafkaOutboxRelay` publishes pending events when `KAFKA_ENABLED=true`; it is off by default so the demo runs without Kafka.
- Python FastAPI worker with `/render`, generated SVG previews, and an optional Kafka consumer that emits `TryOnReady`.
- `TRYON_PROCESSOR=mock` keeps the default flow synchronous; `TRYON_PROCESSOR=worker` calls the Python worker over HTTP.
- Mock overlay provider, swappable for diffusion-based VTON.

## Not done yet

- Guided camera capture (phase 2).
- Avatar version switching/deletion UX (phase 2).
- Orders and ReturnGuard (phase 3).
- Grafana dashboards (phase 4).
