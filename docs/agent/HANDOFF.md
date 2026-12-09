# Handoff

> **Status:** LIVE - rewritten 2026-12-09 (S022). P0-T14 merged; P0-T15 scaffolded on feature branch; ADR-0022 (direct merge to `main`) in force.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 - Foundation and Platform` |
| Phase status | `IN_PROGRESS`; P0-T14 merged to `main` (`1b4514e`, PR #3, CI run 48218074125 green). P0-T15 scaffolded on `feat/p0-dashboards-alerts-t15`. G0 not met. |
| Last completed task | P0-T14 complete (merged). P0-T15 scaffold committed and pushed (`aa557e4`, `0620b9c`). S022: ADR-0022 pushed to `main` (`371dd9d`). |
| Next exact action | When the owner asks to merge T15: squash-merge `feat/p0-dashboards-alerts-t15` into up-to-date local `main`, push `main`, check its CI run (ADR-0022; no PR needed). When Docker is available, run `docker compose -f deploy/compose/docker-compose.dev.yml --profile observability up -d` and capture evidence that Prometheus/Grafana load the provisioned dashboards/alert rules (with `runbook` annotations). Then start P0-T16 on a new branch from `main`. |

## 2. Verification status

| Command / check | Actual result |
|---|---|
| PR #3 merge verification (GitHub API) | PR #3 `state=closed`, `merged_at=2026-12-09T04:45:58Z`, merge commit `1b4514e279d7b1be10dacdd64bee90268435117b` |
| `origin/main` / local `main` sync | `git fetch origin main` + `git switch main` + `git pull --ff-only origin main` => local main at `1b4514e`, clean |
| `docker compose -f deploy/compose/docker-compose.dev.yml --profile observability config --quiet` | exit 0 |
| YAML/JSON parse check (python yaml/json) | ok for prometheus/prometheus.yml, alerts.yml, grafana provisioning, loki/tempo/promtail, 4 dashboard JSON files |
| `git diff --check` (T15 files) | exit 0 (LF/CRLF warnings only) |
| `docker compose ... --profile observability up -d --wait` | Prometheus/Grafana/Loki/Promtail healthy. Tempo initially crashed (`mkdir /tmp/tempo/traces: permission denied`); fixed by `user: "0:0"` in dev compose (`9e418c1`), then Tempo healthy. |
| Prometheus rules (`GET /api/v1/rules`) | 3 alerts loaded, `health: ok`: `ServiceDown` (runbook `docs/ops/deploy-rollback.md`), `OutboxBacklog` (`docs/ops/messaging.md`), `High5xxErrorRate` (`docs/ops/deploy-rollback.md`) |
| Grafana (`/api/health`, datasources, dashboards search) | health ok (11.6.0); datasources Prometheus(default)/Loki/Tempo; dashboards `khmercraft-platform-health`, `khmercraft-checkout-funnel`, `khmercraft-money`, `khmercraft-catalog-quality` |
| Prometheus target | `prometheus:9090` up |
| `.\mvnw.cmd -q verify` | **NOT RUN** - no Java code changed this task |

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

- G0 alert demonstration not fully exercised end-to-end (deliberate 500 -> alert firing). Prometheus rule load/provisioning and runbook annotations are verified.
- Tempo required a dev-only `user: "0:0"` workaround for named-volume permissions; revisit for non-dev hardening.
- P0 G0 still open: alert-fire demo, timed rollback, T16-T17 evidence outstanding.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | normative |
| `deploy/ci/trivy-waivers.txt` | only ADR-0021 CVE ids; removal/changes require evidence/ADR discipline |
| `main` branch | no work-in-progress commits; merge only a finished, verified task by squash-merge + push (ADR-0022), never force-push |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-dashboards-alerts-t15` (pushed to origin) |
| Base | branched from `1b4514e`; `origin/main` now at `371dd9d` (ADR-0022 docs only, no overlap with T15 files) |
| GitHub CLI | not authenticated; not needed under ADR-0022 (CI status read via public GitHub API) |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24` (`JAVA_HOME`); project target release 21 |
| Maven | `mvnw.cmd` on Windows |
| Docker | Available (`29.5.2`, Compose v5.1.4); observability profile started and verified |
| Git remote | origin https://github.com/SoSereysokbotra/java-microservice.git |
