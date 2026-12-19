# Architecture

```mermaid
flowchart LR
    UI[React Frontend] --> GW[API Gateway :8080]
    GW --> AUTH[Auth Service :8084]
    GW --> CAT[Catalogue :8081]
    GW --> AV[Avatar :8085]
    GW --> TRY[Try-On :8086]
    GW --> ORD[Order :8083]
    GW --> RET[ReturnGuard :8087]

    TRY --> K[Kafka]
    K --> W[Python FastAPI Worker :8090]
    W --> OBJ[(Local storage / MinIO)]
    W --> K
    TRY --> RD[(Redis preview cache)]

    ORD --> K
    RET --> K
    RET --> TRY
```

## Request identity

The gateway validates the JWT and forwards:

```text
X-User-Id
X-User-Roles
```

Downstream services trust these headers. In production, the service mesh/network policy must only allow gateway ingress. Local dev mode can accept a manual `X-User-Id` header.

## Core data flow

1. Customer creates an avatar version with consent.
2. Customer starts a try-on job for a product variant, size and occasion/scene.
3. Try-on service stores the job and publishes `tryon.requested` through the outbox.
4. Python worker renders a preview and publishes `tryon.ready`.
5. Frontend polls the job and shows the preview plus size confidence.
6. Checkout stores the `tryOnSessionId` on the order.
7. If a return is requested, ReturnGuard calls Try-On for a summary and scores the return.
