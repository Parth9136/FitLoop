# Phase 3 — Orders and ReturnGuard

**Commits:** `order service add : phase 3`, `returnguard add : phase 3`, `frontend returns add : phase 3`

## Done so far

### `order service add : phase 3`

- Cart with catalogue-priced items (client cannot invent a price).
- Idempotent checkout using `Idempotency-Key`.
- Catalogue stock decrement with a pessimistic lock and insufficient-stock rejection.
- Order snapshots: product name, image, size, colour, price and `tryOnSessionId`.
- Order status lifecycle: `CREATED → PAID → PACKED → SHIPPED → DELIVERED → COMPLETED`.
- Internal endpoints for delivered-unit statistics and returned-quantity updates.

## Pending in this phase

- ReturnGuard policy, risk score, inspection, exchange and idempotent refunds.
- Frontend cart, checkout, order history and return request screens.
