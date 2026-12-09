# Handoff

> **Status:** LIVE — rewritten 2026-12-09 (S020). P0-T14 waiver implemented; awaiting green CI/merge.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS`; P0-T14 waiver committed on `feat/p0-ci-t14` (S020), CI/merge pending; G0 not met |
| Last completed task | P0-T13 merged; P0-T14 code/waiver change implemented locally (S020) |
| Next exact action | Push this commit if not already pushed, then confirm PR #3 CI is fully green (the image scan must pass via the two-ID waiver and the unrestricted report must still print findings). If green, merge PR #3, fast-forward local main, create `feat/p0-t15-*` from merged main, and start P0-T15. Do **not** start P15 before merge. |

## 2. Verification status

| Command / check | Actual result |
|---|---|
| GitHub advisory evidence (S019/S020) | `CVE-2026-47884` and `CVE-2026-47890` affect Spring Framework 6.2.0-6.2.19, `first_patched_version: null` on 6.2 line; fix is 7.0.9 (Boot 4.2). 6.2.19 is last 6.2 release. |
| `python -c "import yaml; yaml.safe_load(open('.github/workflows/ci.yml'))"` | ok |
| waiver guard dry-check (bash/grep/sed/date) | approved IDs only (`CVE-2026-47884 CVE-2026-47890`), exp 2027-06-30 parses as future |
| `.\mvnw.cmd -DskipITs test` (JDK 24) | EXIT 0 |
| `.\mvnw.cmd -q verify` (full, incl. Testcontainers ITs) | **NOT RUN** — Docker daemon unavailable this session (`docker info` cannot connect to dockerDesktopLinuxEngine). CI is authoritative. |
| `git diff --check` | LF/CRLF warnings only |

## 3. Files touched (S020)

| Path | Purpose |
|---|---|
| `.github/workflows/ci.yml` | waiver-scope guard + unrestricted Trivy report pass + fail-closed gate pass using `deploy/ci/trivy-waivers.txt` |
| `deploy/ci/trivy-waivers.txt` | exactly the two approved CVE waivers with expiry (ADR-0021) |
| `docs/decisions/ADR-0021-scoped-vulnerability-waiver.md` | authorizes the scoped waiver; records evidence and constraints |
| `docs/decisions/ADR-INDEX.md` | ADR-0021 row |
| `docs/decisions/open-questions.md` | Q-37 marked RESOLVED by ADR-0021 / option 2 |
| `docs/quality/QUALITY_GATES.md` | §10 waiver policy; scan rows reference waivers |
| `docs/agent/ISSUES.md` | ISS-012 mitigated by scoped waiver |
| `docs/agent/TECH_DEBT.md` | TD-011 repayment (remove waiver on Boot 4 / 7.0.9+) |
| `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md` | documents waiver handling |
| `docs/agent/SESSION_LOG.md`, `docs/agent/HANDOFF.md` | S020 record / snapshot |

## 4. Open decisions

- Q-37 resolved by ADR-0021 (user chose scoped waiver). No Boot 4 upgrade and no broad suppression authorized.
- Q-01 still open (Pact provider checks deferred to P6).

## 5. Known broken / partial

- Full reactor verify with Testcontainers was not runnable locally (Docker unavailable). Do not claim it green locally.
- PR #3 merge is still blocked until CI is green on the waiver commit.
- P0 G0 remains open (alert demonstration, timed rollback, T15-T17 evidence outstanding).

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | normative |
| `deploy/ci/trivy-waivers.txt` | only the two ADR-0021 CVE ids; adding anything requires a new ADR + TD row |
| Trivy gate severity/exit-code/ignore-unfixed settings | must remain fail-closed (ADR-0021/§10) |
| P0-T15+ before T14 merged | phase/branch discipline |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-ci-t14` (PR #3) |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24` (`JAVA_HOME`); project target release 21 |
| Maven | `mvnw.cmd` on Windows |
| Docker | **NOT available** this session (engine pipe missing); Testcontainers ITs cannot run locally |
| Git remote | origin https://github.com/SoSereysokbotra/java-microservice.git |
