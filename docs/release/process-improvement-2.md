# B28 / SCRUM-63 — Process improvement 2

**Owner:** Buse Demirbaş. **Improvement:** reuse the verified backend artifact in CI packaging.

## Before and after evidence

| Measure | Before | After |
| --- | --- | --- |
| Maven package executions in the backend and package jobs combined | 2 (backend verify and Docker's Maven build) | 1 (backend verify; Docker uses the uploaded JAR) |
| Required checks and package result | Backend, frontend and secrets passed; package failed with Maven Central HTTP 429 | All four jobs passed |
| End-to-end package health | No deployment from this CI run | Package job built and health-checked the verified artifact successfully |

- Before: [CI run 49857523065](https://github.com/begumsezer/campusevent/actions/runs/49857523065), [failed package job](https://github.com/begumsezer/campusevent/actions/runs/49857523065/job/153634812367). Maven could not resolve the Spring Boot parent POM due to the registry rate limit.
- Implementation: [commit d2b353e](https://github.com/begumsezer/campusevent/commit/d2b353e), [PR #28](https://github.com/begumsezer/campusevent/pull/28). The root Dockerfile gained a ci-artifact target. CI downloads backend-jar and uses that target; the default local Docker build still builds from source.
- After: [CI run 49858424316](https://github.com/begumsezer/campusevent/actions/runs/49858424316), [successful package job](https://github.com/begumsezer/campusevent/actions/runs/49858424316/job/153637849254).
- Continued verification: [main CI 49891668646](https://github.com/begumsezer/campusevent/actions/runs/49891668646) passed after merge. [Final release workflow 50012387560](https://github.com/begumsezer/campusevent/actions/runs/50012387560) published v1.0.0.

## Evaluation

The extra dependency-resolution/build operation was removed (2 to 1 Maven packaging executions, 50% fewer executions in the two jobs). Packaging succeeded after the change and on main, and the packaged application passed its health check. This is a verified CI process change. It does not eliminate all registry outages; the separate release workflow still builds release images from source.

Retrospective decision: team meeting record/approval has not been supplied. This improvement is documented as implemented and evaluated; its attribution to a specific retrospective meeting remains to be confirmed by the team.
