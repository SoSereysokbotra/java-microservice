# Handoff

> **Status:** LIVE - rewritten 2026-12-09 (S022). P0-T16 seed skeleton done on feature branch.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 - Foundation and Platform` |
| Phase status | `IN_PROGRESS`; T15 merged to `main` (`cb38a99`, CI 48239920479 green). T16 seed skeleton implemented on `feat/p0-seed-skeleton-t16` (local, pushed after commit). G0 not met. |
| Last completed task | P0-T16 scaffold implemented/verified locally (S022). |
| Next exact action | Commit/push `feat/p0-seed-skeleton-t16`, then merge when owner asks (squash-merge to up-to-date local `main`, push `main`, check CI on pushed main per AGENTS/ADR-0022). Then handle P0-T17 (confirm PROGRESS board/init evidence) and remaining G0 items: deliberate 500->alert-fire drill, timed rollback demo. |

## 2. Verification status

| Command / check | Actual result |
|---|---|
| `docker compose -f deploy/compose/docker-compose.dev.yml ps postgres` | postgres healthy (`khmercraft-postgres-1`, Up, 127.0.0.1:5432) |
| `$env:KC_SEED_PROFILE='dev'; ./scripts/seed/dev/run-seed-dev.ps1` (1st run) | exit 0; `BEGIN/DO/COMMIT`; "Dev seed applied." |
| `$env:KC_SEED_PROFILE='dev'; ./scripts/seed/dev/run-seed-dev.ps1` (2nd run, idempotency) | exit 0; same output; no duplicate |
| Postgres query for fixed seed row | `00000000-0000-7000-8000-000000000001|t` present in `reference_service.reference_pings` |
| Non-dev gate check (`KC_SEED_PROFILE=prod`) | refused with "Refusing to run..." (exit 1 from PowerShell wrapper) |
| `docker compose ... --profile observability ...` / Prometheus/Grafana evidence | verified in S021 (T15) |
| `.\mvnw.cmd -q verify` | **NOT RUN** - no Java code changed |

## 3. Files touched (S022)

| Path | Purpose |
|---|---|
| `scripts/seed/dev/README.md` | seed skeleton purpose/rules/run instructions; spec 22.3 data mapping |
| `scripts/seed/dev/seed-dev.sql` | idempotent dev seed skeleton; reference ping row guarded by schema/table existence; TODO blocks for P1/P2/P3/P6/P9 owners |
| `scripts/seed/dev/run-seed-dev.ps1` | dev-profile gated PowerShell runner (`KC_SEED_PROFILE=dev`) |
| `scripts/seed/dev/run-seed-dev.sh` | dev-profile gated bash runner (`KC_SEED_PROFILE=dev`) |
| `docs/phases/PHASE-P0.md` | mark P0-T16 done (skeleton + verification evidence) |
| `docs/agent/PROGRESS.md` | P0 status updated (T16 complete) |
| `docs/agent/HANDOFF.md`, `docs/agent/SESSION_LOG.md` | S022 handoff/log |

## 4. Open decisions

- Q-01 still open (Pact provider checks deferred to P6).
- No new design decisions.

## 5. Known broken / partial

- Seed contains only reference-service skeleton row; domain seed data is intentionally deferred to owning phases (per P0-T16).
- G0 still open: deliberate 500 -> alert fire drill, timed rollback demo, T17/phase close evidence.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | normative |
| `deploy/ci/trivy-waivers.txt` | only ADR-0021 CVE ids |
| `main` branch | only merge when owner asks (ADR-0022 flow) |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-seed-skeleton-t16` |
| Base | `main` at `cb38a99e1c57f97b3d492833a05741d2e629ce40` (CI 48239920479 green) |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24` (`JAVA_HOME`); project target release 21 |
| Maven | `mvnw.cmd` on Windows |
| Docker | Available; local compose Postgres healthy |
| Git remote | origin https://github.com/SoSereysokbotra/java-microservice.git |
