# Handoff

> **Status:** LIVE - rewritten 2026-12-09 (S021). P0-T14 merged; P0-T15 scaffolded on feature branch.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 - Foundation and Platform` |
| Phase status | `IN_PROGRESS`; P0-T14 merged to `main` (`1b4514e`, PR #3, CI run 48218074125 green). P0-T15 scaffolded on `feat/p0-dashboards-alerts-t15`. G0 not met. |
| Last completed task | P0-T14 complete (merged). P0-T15 scaffold/config/docs created locally (S021), not yet committed/PR'd. |
| Next exact action | Review the P0-T15 diff, commit on `feat/p0-dashboards-alerts-t15`, push, open PR, and wait for green CI. If Docker becomes available, run `docker compose -f deploy/compose/docker-compose.dev.yml --profile observability up -d` and capture evidence that Prometheus/Grafana load the provisioned dashboards/alert rules (and that alert rules show `runbook` annotations). Then merge PR and move to P0-T16. |

## 2. Verification status

| Command / check | Actual result |
|---|---|
| PR #3 merge verification (GitHub API) | PR #3 `state=closed`, `merged_at=2026-12-09T04:45:58Z`, merge commit `1b4514e279d7b1be10dacdd64bee90268435117b` |
| `origin/main` / local `main` sync | `git fetch origin main` + `git switch main` + `git pull --ff-only origin main` => local main at `1b4514e`, clean |
| `docker compose -f deploy/compose/docker-compose.dev.yml --profile observability config --quiet` | exit 0 |
| YAML/JSON parse check (python yaml/json) | ok for prometheus/prometheus.yml, alerts.yml, grafana provisioning, loki/tempo/promtail, 4 dashboard JSON files |
| `git diff --check` (T15 files) | exit 0 (LF/CRLF warnings only) |
| Observability stack runtime bring-up | **NOT RUN** - Docker daemon unavailable (`docker info` cannot connect to `dockerDesktopLinuxEngine`) |
| `.\mvnw.cmd -q verify` | **NOT RUN** - no Java code changed; Docker unavailable for Testcontainers ITs |

## 3. Files touched (S021)

| Path | Purpose |
|---|---|
| `deploy/compose/docker-compose.dev.yml` | adds `observability` profile services (prometheus/grafana/loki/tempo/promtail) + volumes |
| `deploy/observability/prometheus/prometheus.yml` | Prometheus scrape config (self + commented reference-service example) |
| `deploy/observability/prometheus/alerts.yml` | 3 baseline alerts (`ServiceDown`, `OutboxBacklog`, `High5xxErrorRate`) with `runbook` annotations |
| `deploy/observability/grafana/provisioning/datasources/datasources.yml` | Prometheus/Loki/Tempo datasources |
| `deploy/observability/grafana/provisioning/dashboards/dashboards.yml` | dashboard file provisioning |
| `deploy/observability/grafana/dashboards/*.json` | 4 dashboards: platform-health, checkout-funnel, money, catalog-quality |
| `deploy/observability/loki/loki.yml` | local Loki config |
| `deploy/observability/tempo/tempo.yml` | local Tempo config (OTLP receiver) |
| `deploy/observability/promtail/promtail.yml` | Docker log scrape to Loki |
| `docs/ops/deploy-rollback.md` (+ messaging/payments/orders/payouts/security/data-repair.md) | 7 new runbook scaffolds from template |
| `docs/ops/RUNBOOK_INDEX.md` | maps all 8 runbooks + alert->runbook rows; marks baseline Prometheus rule mappings |
| `docs/architecture/OBSERVABILITY_AND_SLO.md` | records concrete P0 observability scaffold locations/commands |
| `docs/phases/PHASE-P0.md` | marks P0-T14 done (merged evidence) and P0-T15 done-as-scaffolded (runtime demo pending) |
| `docs/agent/PROGRESS.md` | P0 status updated (T14 complete, T15 in progress) |
| `docs/agent/HANDOFF.md`, `docs/agent/SESSION_LOG.md` | S021 handoff/log |

## 4. Open decisions

- Q-01 still open (Pact provider checks deferred to P6).
- No new design decisions introduced by T15 scaffold.

## 5. Known broken / partial

- Observability stack not runtime-verified in this session (Docker daemon unavailable). `compose config --quiet` and config parsing passed.
- P0 G0 still open: alert demonstration, timed rollback, T16-T17 evidence outstanding.
- Grafana/Promtail/Loki/Tempo image versions are pinned but not pulled/validated here (no Docker).

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | normative |
| `deploy/ci/trivy-waivers.txt` | only ADR-0021 CVE ids; removal/changes require evidence/ADR discipline |
| `main` branch | no direct commits; PR only |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-dashboards-alerts-t15` (local, uncommitted) |
| Base | `origin/main` at `1b4514e279d7b1be10dacdd64bee90268435117b` |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24` (`JAVA_HOME`); project target release 21 |
| Maven | `mvnw.cmd` on Windows |
| Docker | **NOT available** this session (engine pipe missing); compose config validated only |
| Git remote | origin https://github.com/SoSereysokbotra/java-microservice.git |
