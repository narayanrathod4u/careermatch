# Runtime Validation Report

**Generated**: 2026-12-13T20:10:00+05:30
**Target**: D:\careermatch

## Summary

| Step | Status | Exit Code | Details |
|------|--------|-----------|---------|
| Environment | PASS | n/a | Node.js 22.19.0, Java 25.0.5.1, Python 3.11.9, Playwright Chromium available |
| Docker | UNAVAILABLE | n/a | Docker executable/daemon unavailable; H2 file database used |
| Startup | PASS | 0 | Spring Boot healthy on port 8080 and Python worker healthy on 127.0.0.1:8001 |
| Java integration tests | PASS | 0 | 13 tests passed |
| Python tests | PASS | 0 | 16 tests passed |
| Playwright E2E | PASS | 0 | 3 tests passed |

**Overall**: PASS

## Validation Evidence

- Canonical combined test command: `run.cmd test`
- Java: 13 passed, 0 failed, 0 skipped
- Python: 16 passed, 0 failed, 0 skipped
- Playwright: 3 passed, 0 failed
- Live health: `/api/health` returned status `UP` and database `UP`
- Live AI health: `/api/ai/health` returned status `ok`
- Maven report: `backend-java/target/surefire-reports/`
- Python pytest: 16 tests across health, matching, resume, salary, career, and skill-gap routes

## Browser Journeys

| Test file | Journey |
|-----------|---------|
| `e2e/job-search.spec.ts` | Search by role and location, personalize skills, view job details |
| `e2e/saved-jobs.spec.ts` | Save a job, reload browser, verify persisted saved state, remove it |
| `e2e/career-catalog.spec.ts` | Filter the catalog, open a role, validate invalid application input |

## Environment and Gaps

- Docker: unavailable. Infrastructure used the app's H2 database, not Docker.
- Node.js and Playwright Chromium: available.
- Browser E2E: primary Playwright tier used.
- No external Adzuna credentials were configured; live-feed absence was treated as the documented sample-listing mode.
- One Python test dependency emitted a Starlette deprecation warning; it did not fail tests.
