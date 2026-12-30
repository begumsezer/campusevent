# Evidence Index

Single entry point for the evidence of the *Campus Event Registration & Waiting List* project.
Live artifacts are linked rather than copied. Keep this page up to date at every checkpoint
(weeks 2, 4, 6) and update it instead of creating new copies.

- **Sprint 2 checkpoint:** [v0.2.0](https://github.com/begumsezer/campusevent/releases/tag/v0.2.0) at 04d1dd2. [Installation and rollback](release/SCRUM-63.md).
- **Final release:** [v1.0.0](https://github.com/begumsezer/campusevent/releases/tag/v1.0.0), published 28 Dec 2026, source revision `4ebb620` (merge of PR #51, tip of `main`). [CI run on `4ebb620`](https://github.com/begumsezer/campusevent/actions/runs/52378629784) and [Final release workflow run](https://github.com/begumsezer/campusevent/actions/runs/52379145842) both succeeded. This Evidence Index was updated in a later commit, after the tag.
- **Last updated:** 2026-12-30 (corrections of outdated or wrong entries only, prepared with the AI assistant Claude at the request of Mustafa Furkan Yılmaz; previous snapshot: 2026-12-28 by Begüm Sezer)

## 1. Repository and tooling

| Item | Link |
|---|---|
| Repository | https://github.com/begumsezer/campusevent |
| Jira project (key `SCRUM`, backlog B01–B29, epics SCRUM-7 … SCRUM-15) | https://cbusofteng.atlassian.net/browse/SCRUM-15 (epic "Process, Quality Assurance and Evidence"); work items e.g. [SCRUM-19](https://cbusofteng.atlassian.net/browse/SCRUM-19), [SCRUM-34](https://cbusofteng.atlassian.net/browse/SCRUM-34) |
| Documentation space | Confluence space "Campus Event Registration & Waiting List": https://cbusofteng.atlassian.net/wiki/spaces/CERWL/overview; repository `docs/` |
| CI workflow (pipeline as code) | `.github/workflows/ci.yml` (jobs: `secrets`, `backend`, `frontend`, `package`) |
| Secret scan configuration | `.gitleaks.toml` |
| Branch ruleset `main-protection` (Active, no bypass actors, targets `main`) | https://github.com/begumsezer/campusevent/settings/rules/28785963 — rules on: restrict deletions, block force pushes, require a pull request before merging with **1 required approval**, require status checks to pass (**`frontend`** and **`backend`**, GitHub Actions). Visible to repository admins only. Created on 4 December 2026 at 21:40 UTC (5 December, 00:40 Istanbul time) according to GitHub, after PR #12 had been merged. An earlier version of this page gave 29 November, which was wrong |

## 2. Requirements, models and traceability

| Item | Link | Status |
|---|---|---|
| Final SRS review | [Word](SRS-final-review.docx) · [Traceability and open decisions](final-traceability.md) | Review pending |
| SRS (stakeholder elicitation E1–E3, UR/SR/BR/NFR, traceability matrix, business rules, state transitions, ADRs, review log) | `docs/SOFTWARE REQUIREMENTS SPECIFICATION.docx` (added by Emine Çetin, 2026-12-03) | v1.0, review table shows all seven reviewers "Approved" on 03 December 2026 |
| SRS v1.0 baseline page (Confluence, approved 03 Dec 2026, Jira SCRUM-18) | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/2621458/Software+Requirements+Specification+SRS+v1.0+Baseline | v1.0 |
| Class diagrams (domain model, services) and use case diagram | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/2621441/Initial+UML+Models+v1.0+Baseline (author Mustafa Furkan Yılmaz, consolidated by Emine Çetin) | v1.0 |
| Final UML models (Use Case, Domain & Service/Policy Class, Event & Registration State, Sequence diagrams) | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/12419102/Final+UML+Models+v2.0 (author Mustafa Furkan Yılmaz) | v2.0 - Final (updated for CR-01/CR-06 [SRS CR-1/CR-2], B20, B27) |
| Simulated-client feedback records | The client is simulated: team member Göktuğ Kayacı, who is also the Product Owner, played the role of Melisa Yılmaz. SRS section 1.1 (E1 stakeholder interview, Q-1 … Q-9 decisions); prototype feedback: `frontend/docs/stakeholder-feedback.md` (recorded on 3 Dec 2026 in PR #12, before Sprint 2 started); weekly customer feedback record: Stakeholder Feedback Log (https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9404427/Stakeholder+Feedback+Log; customer approvals of the updated SRS, CR-1, CR-2 and the final product acceptance are recorded there, dated 26 Dec 2026) | partly done |
| Requirement review | SRS section 15 (findings RF-01 … RF-07, peer review SCRUM-18) and the approval table dated 3 Dec 2026 | Internal review done. An independent review was **not** carried out: all approvals come from inside the team, because the customer representative was played by a team member |
| Decision records | SRS section 12.4: ADR-1 pessimistic locking, ADR-2 modular monolith, ADR-3 injected `java.time.Clock`, ADR-4 expand/contract migrations | done |
| Story acceptance criteria | [SRS review](SRS-final-review.docx), section 10 and [Jira board](https://cbusofteng.atlassian.net/jira/software/projects/SCRUM/boards/1) | Review story-level exceptions in Jira |
| Clickable prototype | [Sprint 1 UI and prototype](https://www.figma.com/design/VDK5SWilmjPQgQ9aDz6gWq/Campus-Events-%E2%80%94-Sprint-1-UI---Prototype?node-id=0-1&p=f&t=ZPZXBJMbZCbukeiB-0) | Linked in the SRS review copy and on Confluence |
| B03 Stakeholder and Requirements Analysis | [SCRUM-18](https://cbusofteng.atlassian.net/browse/SCRUM-18), B03 Stakeholder Analysis PDF, SRS v1.0 | Stakeholder identification, requirements elicitation, conflicts, assumptions and open questions documented by Göktuğ Kayacı |

## 3. Process records (Scrum)

| Item | Link |
|---|---|
| Team working agreement | `docs/working-agreement.md` (PR #13, merged 2026-12-08) |
| Definition of Done | One per Sprint, in the Sprint Planning Records (row below) |
| Sprint planning and sprint evidence items | Jira [SCRUM-16](https://cbusofteng.atlassian.net/browse/SCRUM-16) B01 Done, [SCRUM-17](https://cbusofteng.atlassian.net/browse/SCRUM-17) B02 Scrum roles and working agreements Done, [SCRUM-37](https://cbusofteng.atlassian.net/browse/SCRUM-37) B14 Sprint evidence, review and release Done, [SCRUM-49](https://cbusofteng.atlassian.net/browse/SCRUM-49) B22 Sprint 2 evidence and interim report (Done, 19 Dec 2026; sub-tasks [SCRUM-50](https://cbusofteng.atlassian.net/browse/SCRUM-50) update TDD, defect, change and risk logs, [SCRUM-51](https://cbusofteng.atlassian.net/browse/SCRUM-51) collect Sprint 2 evidence), [SCRUM-64](https://cbusofteng.atlassian.net/browse/SCRUM-64) B29 final release (Done, 27 Dec 2026; the release was published on 28 Dec) |
| Sprint 1 Review and Retrospective | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9306117/Sprint+1+Review+and+Retrospective (filled 24 Dec 2026 from the Scrum Master's statement: Review and Retrospective on 2 Dec, Google Meet, all six members; card timeline from Jira; improvement action 1 from GitHub data; meeting screenshots to be added to the final report) |
| Sprint 2 Review and Retrospective | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9404417/Sprint+2+Review+and+Retrospective (filled 24 Dec 2026 from the Scrum Master's statement: Review and Retrospective on 18 Dec, Google Meet, all six members; card timeline from Jira; release v0.2.0 entry still TODO) |
| Sprint 2 Demo Evidence (working increment) | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9371679/Sprint+2+Demo+Evidence (B15/SCRUM-38 and B16/SCRUM-41 demo screenshots added; remaining owner entries tracked on the page) |
| Integrated progress report (week 3) | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9306128/Integrated+Progress+Report+Week+3+Interim+Report |
| Sprint 3 Review and Retrospective | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/13664258/Sprint+3+Review+and+Retrospective (filled 28 Dec 2026 from the Scrum Master's statement: the page dates the Review and Retrospective to 28 Dec; the team corrected this on 30 Dec 2026: the meeting took place on 27 Dec and the release was completed on 28 Dec; Google Meet, all six members, Product Owner accepted all seven cards, demonstration by Buse Demirbaş; card status, pull request approvals and release data read from Jira and GitHub; owners and due dates of the improvement actions are proposed and open for the team to confirm; meeting screenshots to be added to the final report) |
| Daily Scrum notes (or documented adaptation) | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/11862024/Daily+Scrum+Notes (filled 24 Dec 2026; card movements per day read from the Jira history). The page says that the Daily Scrum was held every day on Google Meet with all six members. The team corrected this on 30 Dec 2026: it was held almost every day, over WhatsApp and in person after classes; the attendance column is a general statement and was not recorded day by day |
| Sprint Planning records | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/12025857/Sprint+Planning+Records (filled 24 Dec 2026: Planning on the Jira sprint start dates, Google Meet, all six members, as stated by the Scrum Master; goals and cards from Jira; capacity, estimates, commitments, Definition of Done and risks as stated by the Scrum Master and agreed by the team in each Planning meeting; the story-point estimates were worked out with AI assistance, see section 11) |
| Usability test plan and SUS results (NFR-3) | [Protocol and response table](https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/11993105/Usability+Test+Plan+and+SUS+Results). Not carried out: the test was removed from the scope of v1.0.0, so NFR-3 is not verified. |
| Acceptance test run record | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/11993123/Acceptance+Test+Run+Record (S-1 to S-6, 6 scenarios run, 0 failed: S-2, S-4, S-5 and S-6 on the running UI, S-1 and S-3 through automated tests; accepted by the customer representative on 26 Dec 2026) |
| Risk register (owner, likelihood, impact, mitigation) | Working version, https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/7602177/Risk+Register (R-1..R-12; first review prepared on 20 Dec 2026 from verified data; team confirmation is TODO; SCRUM-50 is the card) |
| Process improvements with before/after evidence (need at least 2) | see section 9 |

## 4. Changes (change log)

Change log: https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/98332/Change+Log (last edited 2026-12-27, change numbering standardized to CR-01 to CR-06; the SRS and Jira call CR-01 "CR-1" and CR-06 "CR-2"; customer approval of CR-1 is recorded in the Stakeholder Feedback Log and the Change Log entry, dated 2026-12-26). At least two meaningful changes are required, one of them affecting an already implemented rule. Only real changes are listed; statuses are copied from the page.

| Change ID | Requested by | Affected requirements | Decision / status on the page | Implementation | Link |
|---|---|---|---|---|---|
| **CR-01** (Configurable reserved capacity for a specified student group; called CR-1 in SRS / V4 migration) | Emine Çetin (SCRUM-52) | BR-9, capacity rule | **Approved**, 2026-12-26 (customer approval recorded in the Stakeholder Feedback Log; the code was merged on 2026-12-15, before the formal approval) | SCRUM-52 / B23; PR #27 (commit `7f2d644`), decision table & tests PR #30 | https://github.com/begumsezer/campusevent/pull/27 |
| **CR-02** (Full event joins waiting list instead of 409 EVENT_FULL; changes the already implemented B09 rule) | Emine Çetin (SCRUM-33) | BR-2, B09 full-event criterion, SCRUM-33 / BR-4 | **Under Review** (decision maker: Göktuğ Kayacı, 2026-12-03; team confirmation pending) | SCRUM-32, PR #2, commit `ec45823`; RegistrationServiceTest 12 tests passed | https://github.com/begumsezer/campusevent/pull/2 |
| **CR-03** (Numeric-only event IDs to remove ambiguous mapping) | Göktuğ Kayacı | UR-5, SR-12 | Done; formal approval pending | SCRUM-30 / B07 | [Related B07 PR #9](https://github.com/begumsezer/campusevent/pull/9) |
| **CR-04** (Attendance, event cancellation, capacity changes, PostgreSQL event persistence) | Göktuğ Kayacı | UR-1, SR-13, SR-15, SR-16, NFR-1, NFR-6 | Done, 08 Dec 2026; "final team review pending" | PRs #16, #18, #19, #20 | https://github.com/begumsezer/campusevent/pull/18 |
| **CR-05** (Organizer dashboard and CSV export) | Göktuğ Kayacı | UR-6, UR-7, SR-14, SR-16, NFR-6 | Done, 14 Dec 2026; "formal peer approval pending" | SCRUM-59 / B26, PR #26 | https://github.com/begumsezer/campusevent/pull/26 |
| **CR-06** (Prevent overlapping active event registrations and skip conflicting students on waitlist promotion; called CR-2 in SRS / Jira) | Emine Çetin (SCRUM-58) | UR-1, UR-2, UR-4, SR-1, BR-1, BR-2, BR-5, BR-10 | **Approved**, 2026-12-22 | SCRUM-58 / B25; branch `feature/SCRUM-58-overlapping-events`, commit `9ee33ff`; 58/58 tests passed | (https://github.com/begumsezer/campusevent/pull/36) |

Note: Confluence Change Log numbering is now standardized as CR-01 through CR-06 (CR-01 maps to SRS/Jira CR-1; CR-06 maps to SRS/Jira CR-2).

## 5. TDD examples (at least max(5, team size) = 6 cycles, every member at least one)

Each cycle needs: work item ID, test description, Red revision with failure output, Green revision
with passing output, Refactor revision (or short note that none was useful), and why the Red
failure shows missing behavior. Red revisions are preserved as tags (`tdd/<ID>-red`).
Commit hashes below were read from the repository history. The team's TDD Evidence Log is https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/66003/TDD+Evidence+Log (six cycles TDD-1 … TDD-06, last edited 2026-12-15); failure outputs are quoted from it where it has them.
The log itself says a failure caused by compilation or environment problems is not valid Red evidence, and Red must be a test written before the code. Under that rule TDD-3 (Göktuğ, B18/B19: compilation failure) and TDD-5 (Göktuğ, B26: CI context failure, no test-first Red commit) are weak, and TDD-02 (Buse) has no separate Red/Green commits. The rows below mark this.

| # | Work item | Member | Red (tag / commit + failure output) | Green (commit + passing output) | Refactor | Link |
|---|---|---|---|---|---|---|
| 1 (TDD-1) | SCRUM-29 / B06 event validation (UR-5, SR-9) | Göktuğ Kayacı | `1378634`; 9 event tests, 6 failed: "Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown" (backend 71 run, 65 passed, 6 failed). Tag not created | `862aeb8`; 9/9 passed, CI green | `774347d` (`validateCapacity()`, `validateDates()`) | Jira [SCRUM-29](https://cbusofteng.atlassian.net/browse/SCRUM-29) |
| 2 (TDD-02) | SCRUM-31 / SCRUM-36 B08 / B13 frontend registration eligibility (UR-1, SR-3, BR-3) | Buse Demirbaş | Screenshot `TDD-01-RED.png`: expected false, actual true. No separate Red commit | `TDD-02-GREEN.png`, implementation in `f52e9af`; no separate Green commit | `TDD-03-REFACTOR.png`; 16/16 tests, no separate Refactor commit | `frontend/docs/tdd/registration-tdd.md`, PR #4 |
| 3 (TDD-04) | SCRUM-41 / B16 waiting-list promotion and capacity protection (BR-2, BR-5, BR-6) | Emine Çetin | tag not created; `4554fb7`; RegistrationServiceTest 22 run, 1 failure `expected: WAITLISTED but was: CONFIRMED`, 1 error `422 ... This registration can no longer be cancelled.` | `b832525`; 22/22 passed | `ad81ec2`; 47/47 passed | PR #24 |
| 4 (TDD-06) | SCRUM-32 / B09 registration rules (BR-1, BR-2, BR-3) | Ece Kılıçaslan | tag `tdd/SCRUM-32-red` → `5ad830f`, then `8922889`, `3f1dfc2`, `8d3623c`, `4336ff8`, `d75fb1a`, `cc29162`, `7b6472a`. Missing behavior, not a compile or environment failure: expected CONFIRMED but was null; remaining seats were null; duplicate, full-event, window and unpublished tests threw nothing; the last-seat test confirmed both students. Confluence TDD-06 Evidence section has the GitHub screenshots. | `52fce54`, `fc91c65`, `d945f7d`, `c17b68f`, `2413d74`, `2ab167e`, `f071d57`, `a2d49bd`. PR #2 review ran `mvnw verify`: 56 tests passed. | `f69b5c8` extracts `rejectIfAlreadyRegistered`. Follow-ups `7ad4654` and `ec45823` (full event joins the waiting list). | [PR #2](https://github.com/begumsezer/campusevent/pull/2) (Emine Çetin requested changes, MustafaFurkan0 approved); endpoint [PR #11](https://github.com/begumsezer/campusevent/pull/11) |
| 5 (TDD-07) | SCRUM-33 / B10 waiting list and queue position | Emine Çetin | tag `tdd/SCRUM-33-red` → `0e23a73`; `WaitlistServiceTest`: 17 run, 9 failures, 8 errors (BUILD FAILURE); screenshots added to Confluence TDD-07 | `e4a11a0` | `a070143` (FIFO order and 50% limit into `WaitlistPolicy`) | PR #3 |
| 6 (Confluence log TDD-08 and TDD-09) | SCRUM-19 / B04 JwtService and AuthService login with BCrypt | Mustafa Furkan Yılmaz | **TDD-08:** tag `tdd/B04-SCRUM-19-jwt-red` → `829c712`; `JwtServiceTest`: `Tests run: 3, Failures: 1, Errors: 0, Skipped: 0` (`BUILD FAILURE`); `generateToken_returnsValidTokenWithEmailAndRole` failed with `java.lang.AssertionError: Expecting not blank but was: ""` (missing behavior: JWT generation not implemented, not compile/env error). **TDD-09:** tag `tdd/B04-SCRUM-19-auth-red` → `d7d879f`; `AuthServiceTest`: `Tests run: 5, Failures: 4, Errors: 0, Skipped: 0` (`BUILD FAILURE`); `login_withValidCredentials_returnsValidJwt` failed with `Expecting not blank but was: ""`, while wrong-password, unknown-email, and inactive-user tests failed with `Expecting code to raise a throwable.` (missing behavior: `AuthService.login()` not implemented, not compile/env error). | `51c8592`, `5a15266` | `b7dd5d3` (JwtService as Spring bean with injectable Clock) | PR #5 |
| weak | TDD-3 SCRUM-43 / SCRUM-46 B18 / B19 | Göktuğ Kayacı | Red is a compilation failure (GitHub Actions job 147597936543), which the log's own rule does not accept | 62 tests added | structural refactors | PRs #18, #19, #20 |
| weak | TDD-5 SCRUM-59 / B26 dashboard and CSV | Göktuğ Kayacı | Red is a CI context failure (job 151507700377, ambiguous `GET /api/organizer/dashboard` mapping), no test-first Red commit | 24 tests added | `f19b970` and follow-ups | PR #26 |
| 7 (Confluence log TDD-10) | SCRUM-50 / CI quality gate: `scripts/check-core-coverage.py` accepts `--min` (CI/CD ownership) | Begüm Sezer | tag `tdd/SCRUM-50-red` → `0ffa100` (test file `scripts/test_check_core_coverage.py` only). `pytest`: 1 failed, 2 passed. `test_fails_when_coverage_is_below_a_custom_minimum`: `assert 0 == 1`, the script ignored `--min 95` and exited 0 at 90% coverage (missing behavior, not a compile or environment failure). Output: `docs/evidence/tdd-coverage-gate-red.txt` | `dff5aa7`; 3 passed, output `docs/evidence/tdd-coverage-gate-green.txt` | `0748845` (`argparse`, logic moved into `evaluate()`; 3 passed). `2a7f223` runs the tests in the `backend` CI job | branch `ci/coverage-gate-min-option`, [PR #33](https://github.com/begumsezer/campusevent/pull/33) (approved by gktgkayac on 20 Dec 2026; merged by gktgkayac on 20 Dec 2026 as merge commit `39097ae`, not squashed) |

Every member needs at least one cycle. The Confluence log (ten cycles, TDD-1 to TDD-10) covers all six members, including Mustafa (TDD-08, TDD-09) and Begüm Sezer (TDD-10, row 7). Rows marked weak are not counted as strong evidence. A second cycle is planned (last row). Squash merge removes the Red, Green and Refactor commits from `main`, so the tag `tdd/SCRUM-50-red` and the branch `ci/coverage-gate-min-option` must stay.

Additional required test evidence:
- [x] At least 3 integration tests. Examples in the repository: `AuthControllerIntegrationTest`, `WaitlistIntegrationTest`, `RegistrationPersistenceIntegrationTest`, `RegistrationCancellationIntegrationTest`, `PromotionNotificationIntegrationTest`, `AuditLoggingIntegrationTest`, `DashboardIntegrationTest`, `RegistrationConcurrencyTest` (NFR-1, see `docs/b21-test-environment.md`).
  - Selected integration test evidence:
    - B18: [AttendanceControllerTest.java](../backend/src/test/java/com/campusevents/backend/attendance/AttendanceControllerTest.java) — 10 tests.
    - B19: [EventManagementControllerTest.java](../backend/src/test/java/com/campusevents/backend/event/EventManagementControllerTest.java) — 13 tests.
    - B26: [DashboardIntegrationTest.java](../backend/src/test/java/com/campusevents/backend/dashboard/DashboardIntegrationTest.java) — 7 PostgreSQL integration tests.
  - Additional frontend evidence: `OrganizerDashboardPage.test.tsx` — 6 tests, passed in the [CI run on `4ebb620`](https://github.com/begumsezer/campusevent/actions/runs/52378629784).
- [x] At least 3 acceptance scenarios (SRS scenarios S-1 … S-6): the Given–When–Then criteria are in the Stakeholder Feedback Log (https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9404427/Stakeholder+Feedback+Log); the run record (https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/11993123/Acceptance+Test+Run+Record) lists the results: 6 scenarios run, 0 failed (see section 3)
- [x] Controlled fault-injection check on one important rule: carried out on 29 Dec 2026 on the cancellation deadline (BR-6, SR-7) in a local copy; the fault was never committed. The outputs are in the `fault-injection/` folder of the final report archive, not in this repository; see Section 4.6 of the final report
- [x] Requirement-change test evidence for CR-1: old criterion and decision table `docs/b24-cr1-decision-table.md` (PR #30), revised tests `backend/src/test/java/com/campusevents/backend/event/ReservedCapacityTest.java` and `backend/src/test/java/com/campusevents/backend/registration/ReservedCapacityPersistenceIntegrationTest.java`, regression run: CI run 51544126984 on `main` (24 Dec 2026, all jobs successful, https://github.com/begumsezer/campusevent/actions/runs/51544126984). Customer approval of CR-1 is recorded in the Stakeholder Feedback Log (2026-12-26), after the code was merged on 2026-12-15
- [x] Newer coverage check at the final state: CI run 51544126984 on `main` (commit `4f60f91`, 24 Dec 2026, jobs `secrets`, `backend`, `frontend`, `package` all successful). The gate script `scripts/check-core-coverage.py` printed "Core line coverage: 579/612 (94.61%)" for its ten named core classes (log of the `backend` job). Whole-package figures were not re-read from this run; the older per-package table below is for `f20e578`. Re-check after the last merge before the release tag.
- [x] Coverage report with scope and exclusions (target 80% line on core packages). Source: JaCoCo 0.8.13 report from the `backend-reports` artifact of a CI run (CI run 81 on `main`, the merge of PR #27, commit `f20e578`: https://github.com/begumsezer/campusevent/actions/runs/49505481700). Newer `main` runs exist (run 85, PR #28), so the figures describe the code at `f20e578`; re-check them at final delivery. Result: whole backend 86.7% line coverage (227 of 1,704 lines missed), 85% instruction, 72% branch.
  - Core scope (event, registration x2 packages, waitlist, auth, attendance, audit, dashboard): 87.8% line coverage (202 of 1,660 lines missed) — target met.
  - Per package, line coverage: dashboard 98.5%, audit 95.5%, waitlist 95.1%, attendance 93.0%, `backend.registration` 90.9%, auth 89.3%, `backend.event` 84.4%, `com.campusevents.registration` 71.8%.
  - Outside core scope / exclusions: `notification` 42.9% (35 lines, simulated e-mail outbox adapter), `com.campusevents.common` 25% (4 lines, hello endpoint), `backend` root application class 33% (3 lines), `backend.common` 100%. Including `notification`, coverage is 86.9%.
  - Weak points to mention honestly: branch coverage is 60% in auth and 64% in audit; `com.campusevents.registration` (B09 package) is below 80% on lines.
  - Enforced gate: the `backend` job runs `scripts/check-core-coverage.py` after `./mvnw -B verify`. It reads the JaCoCo XML report and fails the job if line coverage over ten named core classes (RegistrationService, OrganizerCancellationService, StudentCancellationPolicy, WaitlistService, WaitlistPolicy, EventService, EventManagementService, EventCapacityService, AttendanceService, ReservedCapacityPolicy) is below 80%. This class list differs from the package-level core scope above; the script itself has no unit tests yet.

## 6. Continuous integration

| Item | Link |
|---|---|
| CI run history | https://github.com/begumsezer/campusevent/actions |
| Green run with PostgreSQL service container (run #43, PR #14) | https://github.com/begumsezer/campusevent/actions/runs/47676997719 |
| CI runs on `main`, newest first | run 85 (PR #28) https://github.com/begumsezer/campusevent/actions/runs/49891668646 · run 81 (PR #27) https://github.com/begumsezer/campusevent/actions/runs/49505481700 · run 79 (PR #26) https://github.com/begumsezer/campusevent/actions/runs/49502782082 · run 78 (PR #24) https://github.com/begumsezer/campusevent/actions/runs/49501555372 · run 69 (PR #25) https://github.com/begumsezer/campusevent/actions/runs/48869004215 · run 63 (PR #21) https://github.com/begumsezer/campusevent/actions/runs/48532969514 · run 44 (PR #14) https://github.com/begumsezer/campusevent/actions/runs/48004976965 |
| Corrected (green) run on `main` after the security-related failure | run 15 (PR #6, commit `54e7cf5`) https://github.com/begumsezer/campusevent/actions/runs/46927907465. Run 14 (https://github.com/begumsezer/campusevent/actions/runs/46872593024) belongs to the branch of PR #2 |
| JaCoCo reports (artifact `backend-reports` in each run) | see run artifacts |
| Package job: image build, GHCR publish on `main`, test deployment, `/actuator/health` check | `.github/workflows/ci.yml`, `Dockerfile`, `docker-compose.test.yml`, `docs/b21-test-environment.md` |

**Genuine failed pipeline runs** (at least one, with cause and corrective change), as documented in `docs/b21-test-environment.md`:

| Run | Cause | Corrective change | Link |
|---|---|---|---|
| Failed run 1 | After role-based security landed, `WaitlistIntegrationTest` received 401 and `WaitlistControllerTest` lacked a `JwtService` bean | Tests now send a bearer student token and mock `JwtService`; corrected on `main` by PR #6 (`11135cd`) | https://github.com/begumsezer/campusevent/actions/runs/46848260223 |
| Failed run 2 | Same cause, still failing on the follow-up run | same fix | https://github.com/begumsezer/campusevent/actions/runs/46853013601 |
| Run 41 (`6c9a6f2`, branch `feature/B11-database-setup`) | GitHub reports "Invalid workflow file: .github/workflows/ci.yml#L29, error in your yaml syntax": the new `services`/`env` blocks were indented wrongly, so no job started | Re-indented the workflow and moved the database service and env into the `backend` job (`794417c`); run 43 was green | https://github.com/begumsezer/campusevent/actions/runs/47538773153 |
| Run 42 (`546cb94`, same branch) | Same invalid-workflow error on the next push | same fix | https://github.com/begumsezer/campusevent/actions/runs/47539581850 |
| B18 compilation failure (job 147597936543) | Missing event ownership and locking methods | Synchronized attendance implementation with updated event services | [PR #18](https://github.com/begumsezer/campusevent/pull/18) |
| B26 application context failure (job 151507700377) | Duplicate dashboard endpoint mapping | Introduced a separate statistics endpoint and updated tests and API documentation | [PR #26](https://github.com/begumsezer/campusevent/pull/26) |
Runs 41 and 42 are genuine failed runs with a cause and a fix, but they fail before any test runs; the two test-related failures above are the stronger example for the "failed pipeline" requirement.

## 7. Git collaboration and reviews

Every normal feature or bug-fix PR must be reviewed by another member before merging. Source: the closed-PR list on GitHub (screenshot of 2026-12-16) for review status and check counts; "merged by" comes from the merge commits in Git. The list shows only the review state, not the reviewer's name, so the reviewer is named only where the PR page was read (#1, #2, #14).

| PR | Title | Author | Review status on GitHub | Merged by | Notes |
|---|---|---|---|---|---|
| #1 | B01: add Spring Boot and React skeleton with CI | begumsezer | Approved by ecekilicaslan15 (2026-12-01) | ecekilicaslan15 | 2 checks passed |
| #2 | B09: register a student within capacity and the registration window | ecekilicaslan15 | Emine0010 requested changes, MustafaFurkan0 approved (2026-12-02) | Emine Çetin | 2 checks passed; reviewer ran 56 tests locally |
| #3 | SCRUM-33: Waiting list and queue position | Emine0010 | **Review required**: MustafaFurkan0 requested, no review submitted | Emine0010 (author) | Self-merge without review; 2 checks |
| #4 | Implement B08 and B13 frontend features with unit tests | busedemirbass | **Review required** | Emine Çetin | 2 checks; 1 comment |
| #5 | B04-SCRUM-19: Implement User Authentication (JWT & BCrypt) | MustafaFurkan0 | **Review required** | busedemirbass | 2 checks |
| #6 | fix(SCRUM-19): update waitlist tests for Spring Security | MustafaFurkan0 | **Review required** | MustafaFurkan0 (author) | Fix for the failed pipeline, see section 6 |
| #7 | B05-SCRUM-20: Role-Based Access Control and Ownership Validation | MustafaFurkan0 | **Review required** | MustafaFurkan0 (author) | 2 checks |
| #8 | Feature/scrum 29 b06 create and validate events | gktgkayac | **Review required**  | gktgkayac, squash merge as `82a4665` (CI run 30) | 2 checks; 9 commits including the TDD Red/Green/Refactor commits |
| #9 | B07: Edit and Publish Events | gktgkayac | **Review required** | gktgkayac, squash merge (inferred from CI run 33 on `main`, commit `6bbd5eb`) | 2 checks |
| #10 | Feature/b06 b07 remaining seats | gktgkayac | **Review required** | gktgkayac, squash merge (inferred from CI run 35, commit `c94bf4e`) | 2 checks |
| #11 | B09: add the student registration endpoint | ecekilicaslan15 | Approved | busedemirbass | 2 checks |
| #12 | Integrate B08 and B13 with student backend APIs | busedemirbass | **Review required** | busedemirbass (author) | 2 checks |
| #13 | B01: add team working agreement | begumsezer | Approved | gktgkayac | 2 checks; 1 comment |
| #14 | Feature/b11 database setup | begumsezer | MustafaFurkan0: changes requested 2026-12-05, approved 2026-12-08 | MustafaFurkan0 | 2 checks; review found `services`/`env` blocks under the frontend job, fixed in `794417c`; 4 comments |
| #15 | Codex/b17 student registrations | busedemirbass | Approved | gktgkayac, squash merge (inferred from CI run 58, commit `4ed5ad2`) | 2 checks |
| #16 | B06-B07: Prepare event management for Sprint 2 | gktgkayac | Approved | ecekilicaslan15 | 2 checks |
| #17 | B18: Implement organizer attendance management | gktgkayac | Closed, not merged (draft, review required) | n/a | Replaced by #18 |
| #18 | B18: Synchronize attendance branch with updated main | gktgkayac | Approved | ecekilicaslan15 | 2 checks |
| #19 | B19: Implement event cancellation and capacity management | gktgkayac | Approved | ecekilicaslan15 | 2 checks |
| #20 | B18-B19: Add REST API integration tests | gktgkayac | Approved | MustafaFurkan0 | 2 checks; 2 comments |
| #21 | B21: Persist registrations and prove capacity under concurrency | ecekilicaslan15 | Approved | Emine Çetin | 4 checks |
| #22 | Document local setup and run PostgreSQL with Docker Compose | busedemirbass | Approved | gktgkayac, squash merge (inferred from CI run 60, commit `c4a9917`) | 2 checks |
| #23 | Feature/b15 scrum 38 registration cancellation | MustafaFurkan0 | Approved | gktgkayac, squash merge (inferred from CI run 67, commit `2b01771`) | 4 checks; 1 comment |
| #24 | Feature/scrum 41 waitlist promotion | Emine0010 | Approved | Emine Çetin (author, after approval) | 4 checks; 1 comment |
| #25 | B20-SCRUM-47: implement persistent audit logging, admin endpoint, and integration tests | MustafaFurkan0 | Approved | MustafaFurkan0 (author, after approval) | 4 checks |
| #26 | B26: Implement organizer dashboard and CSV export | gktgkayac | Approved | Emine Çetin | 4 checks; 1 comment |
| #27 | SCRUM-52 (CR-1): Implement configurable reserved-capacity mechanism | Emine0010 | Approved | MustafaFurkan0 | 4 checks; 1 comment |
| #28 | Codex/b2 final (branch `b2-final`, CI run 85, commit `04d1dd2`) | busedemirbass | Approved (gktgkayac, 16 Dec) | gktgkayac, 16 Dec | The reviewer also merged the PR |
| #29 | docs: add Evidence Index draft (B20) | begumsezer | Approved (MustafaFurkan0, 17 Dec; one more review comment from ecekilicaslan15) | begumsezer, 18 Dec | Merge was blocked earlier by a failing `backend` check (defect D-5, section 7) |
| #30 | B24: record the CR-1 decision and cover reserved seats on PostgreSQL | ecekilicaslan15 | Approved (Emine0010, 17 Dec) | Emine0010, 17 Dec | |
| #31 | B27-SCRUM-61: implement admin organizer management, audit history UI, and security verification tests | MustafaFurkan0 | Approved (begumsezer, 18 Dec; gktgkayac, 19 Dec) | gktgkayac, 19 Dec 2026 (main at `54eb062`, CI on main succeeded) | |
| #32 | docs: add TDD cycle for coverage gate to evidence index | begumsezer | Approved (gktgkayac, 20 Dec) | gktgkayac, 20 Dec | |
| #33 | Ci/coverage gate min option (TDD-10) | begumsezer | Approved (gktgkayac, 20 Dec) | gktgkayac, 20 Dec, merge commit `39097ae` | |
| #34 | B26 Dashboard Frontend | gktgkayac | Approved (begumsezer, 20 Dec) | gktgkayac, 20 Dec, merge commit `02124fd` | |
| #35 | Revise evidence index for CR-1 and TDD-07 | Emine0010 | Approved (gktgkayac and MustafaFurkan0, 22 Dec) | gktgkayac, 22 Dec | |
| #36 | SCRUM-58 (CR-2 / BR-10): prevent overlapping active event registrations | Emine0010 | Approved (MustafaFurkan0, 22 Dec) | MustafaFurkan0, 22 Dec, merge commit `4795264` | |
| #37 | Revise change request entries and numbering | Emine0010 | Approved (gktgkayac, 22 Dec) | gktgkayac, 22 Dec | |
| #38 | docs: fix TDD-10 reference and PR #33 review data in Evidence Index | begumsezer | Approved (MustafaFurkan0, 24 Dec) | begumsezer, 24 Dec, merge commit `5b8fc45` | `backend`, `frontend`, `secrets` passed; merged after approval by another member |
| #39 | docs: draft v0.2.0 release notes, status note for v1.0.0 | begumsezer | Approved (MustafaFurkan0, 24 Dec) | begumsezer, 24 Dec, merge commit `6db1ebf` | |
| #40 | Revise CR-01 status and update Change Log entries | Emine0010 | Approved (MustafaFurkan0, 24 Dec) | MustafaFurkan0, 24 Dec, merge commit `4f60f91` | |

Review gap: nine merged PRs from the first sprint (#3 to #10 and #12) show "Review required" on GitHub, meaning no approving review was recorded. #3, #6, #7 and #12 were also merged by their own author. Every PR from #11 onward except #12 shows an approval, and the working agreement (PR #13) was merged on 2026-12-08. State this openly in the Sprint review / retrospective. The ruleset was created on 4 December 2026 at 21:40 UTC, after these merges, so they did not bypass an active rule. Not every PR was reviewed.

Evidence that a failed CI check blocks merging: the `main-protection` ruleset (section 1) requires the `frontend` and `backend` status checks and one approval before merging into `main`, and `ci.yml` makes the `package` job depend on all other jobs (`needs`), so packaging and the GHCR publish stop when a check fails. Screenshot of pull request #29 on 16 December 2026 (23:30 local time): [docs/evidence/pr29-merge-blocked-2026-12-16.png](evidence/pr29-merge-blocked-2026-12-16.png). It shows "Review required" (at least 1 approving review), the required `backend` check failing (Docker Hub rate limit, see defect D-5 in the Defect Log), the `package` job skipped, `frontend` and `secrets` successful, and "Merging is blocked". Failed run: https://github.com/begumsezer/campusevent/actions/runs/49897662955. The checks of the same pull request passed later in [run 50026846799](https://github.com/begumsezer/campusevent/actions/runs/50026846799). The ruleset dates from 4 December 2026 (21:40 UTC), after PRs #3 to #10 and #12 had been merged, so it did not apply to those merges.

## 8. Delivery and operation

| Item | Link |
|---|---|
| Local setup guide (PostgreSQL, `.env`, run) | `README.md` ("Run locally", "Run tests") |
| Database migrations (Flyway) | `backend/src/main/resources/db/migration/` (V1 schema by begumsezer, V2 notification outbox, V3 audit action type, V4 reserved capacity) |
| Synthetic seed data (dev profile only) | `backend/src/main/resources/db/seed/R__seed_dev_data.sql` |
| Environment template (no real credentials) | `backend/.env.example` |
| Docker image | `Dockerfile` |
| Docker Compose (local database) | `compose.yaml` (PostgreSQL on 127.0.0.1:55432) |
| Test-environment deployment and health check | `docker-compose.test.yml`; `package` job in `ci.yml` polls `/actuator/health` for `UP`; see `docs/b21-test-environment.md` |
| Test-environment documentation | `docs/b21-test-environment.md` |
| Registry publishing | GHCR image on `main` pushes (`ci.yml`). Screenshots taken 18 December 2026: [package page with `latest` and commit-tagged versions](evidence/ghcr-package-versions-2026-12-18.png) (newest tag `1bb328b`, the merge of PR #29) and the ["Publish the image" step of the `package` job, run 50362975292](evidence/ci-publish-step-run-50362975292.png) |
| `.env.example` check | `.env.example` and `backend/.env.example` contain only local development placeholders (checked 18 December 2026); the real `.env` is in `.gitignore`; the `secrets` job (gitleaks) passes on `main` |
| Recovery or rollback evidence | [SCRUM-63](release/SCRUM-63.md) · [Probe results](release/evidence/scrum63-v020.json) |
| Dashboard / CSV API documentation | `docs/B26_DASHBOARD_API.md` |
| Organizer dashboard frontend | `frontend/src/pages/OrganizerDashboardPage.tsx`, `frontend/src/pages/OrganizerDashboardPage.css` |
| Dashboard API integration | `frontend/src/api/dashboardApi.ts` |
| Organizer login and navigation | `frontend/src/pages/LoginPage.tsx`, `frontend/src/App.tsx` |
| Dashboard frontend tests | `frontend/src/pages/OrganizerDashboardPage.test.tsx` — 6 tests, passed in the [CI run on `4ebb620`](https://github.com/begumsezer/campusevent/actions/runs/52378629784) |
| User guide (v1.0) and known limitations | https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/12419139/User+Guide+v1.0 — Student, Organizer, and Admin workflows with screenshots (SCRUM-64) |

## 9. Defects and learning

| Item | Link |
|---|---|
| Defect log (at least 3 significant defects or labelled diagnostic exercises) | Working version, https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/7503876/Defect+Log (seven defects D-1..D-7 with cause, fix and CI evidence; content owner Buse; the permanent fix for D-5 was merged in [PR #45](https://github.com/begumsezer/campusevent/pull/45)). |
| Process improvement 1 (before / after) | Independent approval for every pull request: Sprint 1 PRs #2 to #12 had an approving review from another member in 2 of 11 cases, PRs #13 to #31 (without closed #17) in 18 of 18 (GitHub reviews, counted 20 Dec 2026). Recorded in https://cbusofteng.atlassian.net/wiki/spaces/CERWL/pages/9306117/Sprint+1+Review+and+Retrospective; the team still has to confirm it at the retrospective; the ruleset was created on 4 Dec 2026 at 21:40 UTC, between the two groups |
| Process improvement 2 (before / after) | CI package job reuses the verified backend JAR (Maven packaging runs once instead of twice), recorded by Buse in the Defect Log (before: run 49857523065 concluded "failure", after: run 49858424316 concluded "success", both on 16 Dec 2026; the cause of the earlier failure was not checked, so the link to the packaging change is not verified). Retrospective confirmation is pending |
| B06–B07 remaining-seat defect | Missing remaining-seat information corrected through capacity and registration calculations. Regression evidence: StudentEventControllerTest.java, PR #10 |
| B18 attendance integration defect | Missing event ownership and locking methods resolved through branch synchronization. Regression evidence: AttendanceControllerTest.java, PR #18 |
| B26 dashboard endpoint defect | Duplicate REST endpoint mapping corrected using a dedicated statistics endpoint. Regression evidence: DashboardIntegrationTest.java, PR #26 |

## 10. Contribution records

Each member must be able to explain an identifiable contribution (requirements, tests,
implementation, review, diagnosis). Commit counts from `git log` on 2026-12-16 (all branches merged to `main`): gktgkayac 76, Ece Kılıçaslan 26 (+4 as ecekilicaslan15), Mustafa Furkan Yılmaz 21, Emine Çetin 18, busedemirbass 13, begumsezer 6.

| Member | Main contributions (with links to PRs / issues) |
|---|---|
| Begüm Sezer | Skeleton and CI (PR #1), working agreement (PR #13), PostgreSQL/Flyway V1 schema, CI database service and synthetic seed data (PR #14); Evidence Index; Scrum records (Daily Scrum notes, Sprint Planning records, Sprint 1 and 2 Review and Retrospective pages, filled 24 Dec 2026), Sprint 3 closeout page; final-state documentation PRs #38, #39, #41 |
| Emine Çetin | SRS consolidation, change log and TDD log lead; waiting list (PR #3), promotion (PR #24), review of B21 (PR #21), reserved capacity CR-1 (PR #27), dashboard (PR #26 review/merge) |
| Ece Kılıçaslan | Requirements elicitation; B09 registration rules and TDD-06 (PR #2, PR #11); B21 PostgreSQL registration persistence, concurrency test and test-image health check (PR #21); B24 decision table and regression tests for CR-1 (PR #30) |
| Mustafa Furkan Yılmaz | UML and architecture (`Initial UML Models v1.0`, `Final UML Models v2.0`); User Guide v1.0 and known limitations (`SCRUM-64`); B04 authentication (`PR #5`, `PR #6` security test fix, `TDD-08`/`TDD-09`); B05 role-based access control (`PR #7`); B15 registration cancellation and waiting-list withdrawal (`PR #23`, Sprint 2 demo evidence); B20 audit logging (`PR #25`); B27 admin organizer management, audit history UI and security verification tests (`PR #31`); Integrated Progress Report §4 and Sprint 1/2 review evidence (`SCRUM-19`, `SCRUM-20`, `SCRUM-38`, `SCRUM-47`); reviews/approvals of PRs #2, #14, #29, #35, #36, #38, #39, #40, #41 (and merges of #14, #20, #27, #36, #40, #41). |
| Göktuğ Kayacı (gktgkayac) | Product Owner and QA; B03 stakeholder and requirements analysis; B06 event creation and validation (PR #8); B07 event editing, publishing and lifecycle management (PR #9); remaining-seat calculations (PR #10); PostgreSQL event persistence (PR #16); B18 attendance management (PR #18); B19 event cancellation and capacity management (PR #19); REST API integration tests (PR #20); B26 organizer dashboard backend and UTF-8 CSV export (PR #26); B26 organizer dashboard frontend, API integration and frontend tests; TDD-1, change management documentation, peer reviews and pull request collaboration. |
| Buse Demirbaş | UI/UX prototype; frontend B08 / B13 with Vitest TDD log (PR #4), B17 student registrations (PR #15), Docker Compose for local PostgreSQL |

## 11. AI usage log

Each entry describes how a team member used generative AI, which outputs they kept and how they verified them.

Ece Kılıçaslan, recorded 2026-12-17: I used an AI assistant to draft the TDD-06 Confluence entry from the existing B09 commits, to explain the B21 RegistrationService merge, and to identify the empty Evidence Index row. I checked the commit hashes, pull requests #2, #11 and #21, and the recorded test results before keeping the text. The registration rules and tests were already committed on 2026-12-01. No client meeting, TDD failure, review or pipeline run was invented.
Correction to this entry, recorded 2026-12-30 from Ece Kılıçaslan's statement: the tool was Cursor, and it also supported code, tests and documentation in B09 (including TDD-06), B21 and B24. The entry of 17 December named only documentation and explanation.
Göktuğ Kayacı, recorded 2026-12-19: I used an AI assistant to support backend, test preparation, debugging and documentation. Implementation outputs were reviewed through source code, pull requests and CI checks.
Emine Çetin, recorded 2026-12-22: I used an AI assistant to help draft and format documentation entries (Change Log and TDD Evidence Log). All commit hashes, pull request links, and statuses were checked manually against the repository and Jira before updating the pages.
Mustafa Furkan Yılmaz, recorded 2026-12-27: I used an AI assistant to help scaffold backend admin/security code and tests (B27 / SCRUM-61), draft frontend components and tests, debug test and authentication issues, update the PlantUML v2.0 diagrams, and draft documentation (Integrated Progress Report §4, User Guide v1.0, and Evidence Index entries). All code, pull requests, CI runs, screenshots, and published Confluence pages were manually executed, reviewed, and verified before submission.
Begüm Sezer, recorded 2026-12-27: I used an AI assistant to work out the story-point estimates of the Sprint Planning records from the Jira cards. The Planning meetings were held on Google Meet with all six members on 29 November, 6 December and 17 December 2026 (team approval obtained).

Buse Demirbaş, recorded 2026-12-28: I used OpenAI Codex to help implement the student registration history and notifications ([B17, PR #15](https://github.com/begumsezer/campusevent/pull/15)), troubleshoot local sign-in, and document the Docker Compose setup. I also used Codex to prepare the [SRS traceability review](final-traceability.md) and run the [SCRUM-63 rollback rehearsal](release/SCRUM-63.md). The automated checks compared the application images, health response, student login and visible registrations before and after rollback. I kept the local rehearsal separate from the independent installation because the automated run could only verify the technical setup.
