# ADR-0017 — Service Module Structure

> **Status:** Accepted · **Date:** P0 planning · **Deciders:** Architecture, Engineering Lead
> **Supersedes:** nothing · **Superseded by:** — · **Affects:** every service module, `ENGINEERING_STANDARDS.md` §2, spec §11.3 vs §23.3

---

## Context

The specification contains two different internal layouts for a service:

- **§11.3** prescribes **package-by-feature**: `product/ProductController.java`, `product/ProductService.java`, `product/ProductRepository.java`, `product/dto/`, `product/event/`.
- **§23.3** — which §19.0 declares normative and which §23.5 ranks highest — prescribes a **layer-first** skeleton under `dev.khmercraft.<name>`: `api/`, `domain/`, `repo/`, `service/`, `event/`, `config/`.

Both have merit. Layer-first makes cross-cutting rules (no controller touching a repository, transactions only in `service/`) mechanically checkable with ArchUnit. Package-by-feature keeps a change local and makes a bounded context visible in the tree. An implementing agent that picks arbitrarily will produce a codebase where half the services cannot be reviewed against either rule.

## Decision

Use the **normative §23.3 skeleton as the top level**, and group by aggregate **inside** `api/`, `domain/`, `repo/` and `service/`:

```text
src/main/java/dev/khmercraft/order/
├── OrderApplication.java
├── api/
│   ├── OrderController.java
│   ├── SellerOrderController.java
│   ├── dto/  (records)
│   └── error/OrderExceptionHandler.java
├── domain/
│   ├── order/Order.java, OrderItem.java, OrderStatus.java, OrderNumber.java
│   ├── order/OrderStateMachine.java
│   └── pricing/DeliveryFee.java
├── repo/order/OrderRepository.java
├── service/
│   ├── order/OrderService.java
│   ├── order/OrderTransitionService.java
│   └── checkout/CheckoutSaga.java
├── event/
│   ├── outbox/OrderEventPublisher.java
│   └── consumer/PaymentEventConsumer.java
└── config/  (security, clients, properties, OpenAPI)
```

Rules that follow from this decision:

1. **Layers are top-level, aggregates are sub-packages.** A service with one aggregate may omit the inner package.
2. **Package root is `dev.khmercraft.<service>`** (per §23.3), not `com.khmercraft`. The aggregator groupId stays `com.khmercraft`; only the Java package changes.
3. **No `utils/` or `common/` inside a service.** Shared code goes to `platform-*` and is reviewed as a platform change.
4. **ArchUnit enforces the direction:** `api → service → domain ← repo`; `domain` depends on nothing; no `@Transactional` outside `service/`; no repository use from `api/`.
5. **DTOs are records and never live in `domain/`** — they live beside the controller that binds them.

## Consequences

**Positive.** The normative skeleton is honoured, so an agent reading §23.3 and the code sees the same shape. Layer rules become machine-checkable. Aggregate grouping keeps a change local enough that a reviewer can see the whole feature.

**Negative.** Deep paths for large services (`service/order/checkout/...`). Two conventions in the specification mean every agent must read this ADR; it is therefore linked from `ENGINEERING_STANDARDS.md` §2.1 and `AGENTS.md` §1.

**Neutral.** A future service split moves sub-packages rather than files, which is cheaper than the reverse.

## Compliance

- New services are scaffolded from the template in `platform-test`/archetype before their first endpoint is written.
- ArchUnit tests are part of every service's test suite; a violation fails the build.
- `ENGINEERING_STANDARDS.md` §2.1 is the operational statement of this ADR; it must not diverge from it.

---

*To change this decision, write a superseding ADR and update `ENGINEERING_STANDARDS.md` §2 in the same change.*
