# Phase 3 — Orders and ReturnGuard

**Commits:** `order service add : phase 3`, `returnguard add : phase 3`, `frontend returns add : phase 3`

## Done

### `order service add : phase 3`

- Cart with catalogue-priced items (client cannot invent a price).
- Idempotent checkout using `Idempotency-Key`.
- Catalogue stock decrement with a pessimistic lock and insufficient-stock rejection.
- Order snapshots: product name, image, size, colour, price and `tryOnSessionId`.
- Order status lifecycle: `CREATED → PAID → PACKED → SHIPPED → DELIVERED → COMPLETED`.

### `returnguard add : phase 3`

- Eligibility checks: delivered-only, duplicate active return, quantity limits.
- Explainable risk score with reason codes and policy version.
- Signals: return history, bracketing, ignored size recommendation, prior inspection issues, quick wrong-size return, festival scene, SKU fit-complaint rate and exchange history.
- Decision routes: `GREEN`, `EXCHANGE_FIRST`, `AMBER`, `MANUAL_REVIEW`, `RED`, `PRODUCT_FIT_ISSUE`.
- Warehouse inspection with tag/condition/SKU-match evidence.
- Idempotent mock refunds and full audit trail.
- Return events written to a Kafka outbox in the same transaction as the return state change.

## Pending in this phase

- Frontend cart, checkout, order history and return request screens.
