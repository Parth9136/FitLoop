# FitLoop

**Virtual Try-On and Trust-Based Returns Platform for Fashion Ecommerce**

FitLoop solves two connected problems:

1. **Before purchase:** customers cannot imagine how a kurta/dress will look on *their own* body, so they order multiple sizes and return most of them.
2. **After purchase:** some customers wear an outfit and return it as “wrong size” or “not as expected”, causing resale loss.

The platform gives every customer a personal try-on preview using their own photo, a size-confidence recommendation, and an occasion preview. If a return still happens, the ReturnGuard service uses the try-on history to route the return fairly — instant refund, exchange-first, inspection, manual review, or rejection.

> **Phase 4 (Grafana/analytics) is intentionally not implemented yet.** It will be added after phases 1–3 are complete.

---

## Build phases and commits

| Phase | Commit message | What is included |
|---|---|---|
| 1 | `project scaffold add : phase 1` | Repo structure, wrappers, docker-compose infra, docs |
| 1 | `spring services add : phase 1` | Gateway, auth, catalogue, avatar, try-on services |
| 1 | `frontend add : phase 1` | Stylish React storefront, single-photo upload, try-on polling |
| 1 | `kafka add : phase 1` | Kafka topics, outbox, Python worker integration |
| 2 | `camera capture add : phase 2` | Guided live camera with front/side/back pose guide |
| 2 | `avatar versioning and consent add : phase 2` | Avatar versions, consent, deletion flow |
| 3 | `order service add : phase 3` | Cart, checkout, order status lifecycle |
| 3 | `returnguard add : phase 3` | Return policy, risk scoring, inspection, idempotent refunds |
| 3 | `frontend returns add : phase 3` | Order history and return request screens |
| 4 | *pending* | Prometheus/Grafana dashboards and A/B return-rate proof |

---

## Services and ports

| Service | Port | Purpose |
|---|---:|---|
| `api-gateway` | 8080 | JWT validation, routing, header injection |
| `catalogue-service` | 8081 | Products, variants, size charts, garment assets |
| `order-service` | 8083 | Cart, checkout, order lifecycle |
| `auth-service` | 8084 | Register/login, JWT issue |
| `avatar-service` | 8085 | Photo capture metadata, versions, consent, storage |
| `tryon-service` | 8086 | Try-on jobs, size confidence, preview cache |
| `return-service` | 8087 | ReturnGuard policy, risk score, inspection, refund |
| `python-worker` | 8090 | FastAPI inference worker (mock provider by default) |
| `frontend` | 5173 | React storefront and studio |

---

## Quick start

```bash
cp .env.example .env
docker compose up -d postgres redis

# Optional: start Kafka and set KAFKA_ENABLED=true in .env
docker compose up -d kafka

# Terminal 1
cd python-worker && python -m venv .venv && .venv/Scripts/activate && pip install -r requirements.txt && uvicorn main:app --port 8090

# Terminal 2
cd auth-service && ./mvnw spring-boot:run

# Terminal 3
cd catalogue-service && ./mvnw spring-boot:run

# Terminal 4
cd avatar-service && ./mvnw spring-boot:run

# Terminal 5
cd tryon-service && ./mvnw spring-boot:run

# Terminal 6
cd order-service && ./mvnw spring-boot:run

# Terminal 7
cd return-service && ./mvnw spring-boot:run

# Terminal 8
cd api-gateway && ./mvnw spring-boot:run

# Terminal 9
cd frontend && npm install && npm run dev
```

Open `http://localhost:5173`.

> On Windows, use `.\mvnw.cmd` instead of `./mvnw`.

### One-command demo on Windows

From the repo root:

```powershell
powershell -ExecutionPolicy Bypass -File .\run-demo.ps1
```

It opens one window per service plus the frontend. No Docker or Kafka is needed — the default mock try-on provider and H2 databases work out of the box. The login form is pre-filled with the seeded demo user `parth@example.com / password123`.

---

## Try-on provider

The default provider is a **mock compositor** that produces a stylised preview locally. It is intentionally swappable:

```text
TryOnProvider
 ├── MockOverlayProvider        (default, no GPU)
 └── DiffusionTryOnProvider     (plug your diffusion model / managed API here)
```

The Java service talks to the Python worker over HTTP, and the worker exposes the same provider interface.

---

## Documentation

- `docs/ARCHITECTURE.md`
- `docs/PHASE-1.md`
- `docs/PHASE-2.md`
- `docs/PHASE-3.md`
- `docs/PHASE-4-PENDING.md`
