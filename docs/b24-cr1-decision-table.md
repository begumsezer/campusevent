# B24 — CR-1 reserved capacity decision table and regression

Work item: SCRUM-55 (B24). Requirement: BR-9. Related implementation: SCRUM-52, pull request #27.

This record does not approve Confluence CR-01. That entry is the earlier waiting-list change and is still waiting for the Product Owner's decision. Jira CR-1 / BR-9 is the reserved-capacity rule already implemented on `main`.

## Original rule

A published event with a free confirmed seat accepts the student. A second active registration is rejected. When no confirmed seat remains, the student joins the waiting list. Promotion gives the freed seat to the earliest waiting student, and the confirmed count never exceeds capacity.

## Revised rule

Before `reservationReleaseAt`, `reservedCapacity` seats are held for `reservedGroup`. Any student may take a general seat. A student outside the group cannot take a held seat. A student in the group can. At and after `reservationReleaseAt`, unused held seats become general seats. An existing confirmed registration stays confirmed. Duplicate active registrations stay rejected. Confirmed registrations still cannot exceed total capacity.

## Decision table

Conditions are evaluated at registration time. `C` means confirmed, `W` means waiting list.

| Free seats | Release reached | Student in reserved group | General seat free | Held seat free | Result |
| --- | --- | --- | --- | --- | --- |
| No | Any | Any | No | No | W |
| Yes | No | No | Yes | Any | C |
| Yes | No | No | No | Yes | W |
| Yes | No | Yes | Any | Yes | C |
| Yes | Yes | Any | Yes | Any | C |

Promotion uses the same seat check. The earliest waiting student who can occupy a seat is promoted. A waiting student who cannot occupy a held seat stays in the queue.

## Tests kept and tests added

Pull request #27 already covers configuration, rejection of an invalid reserve, organizer authorization, a non-eligible student before release, and promotion when the release time is reached.

B24 adds regression coverage without replacing those tests:

- `reservedSeatStaysRestrictedUntilTheReleaseInstantThenOpens` checks one second before, exactly at, and one second after `reservationReleaseAt`. The original confirmed registration stays confirmed.
- `twoNonEligibleStudentsCannotBothTakeTheLastGeneralSeat` checks that one general seat cannot be confirmed twice.
- `ReservedCapacityPersistenceIntegrationTest` runs the same capacity rule on PostgreSQL.

No earlier registration test was rewritten. The old expectations remain valid for an event with no reserved seats.

## Regression

`RegistrationServiceTest`, `ReservedCapacityTest`, and `ReservedCapacityPersistenceIntegrationTest` are the checks for this change. A confirmed count above capacity, a second active registration, or a non-eligible student taking a held seat before release is a failure.

The PostgreSQL test first failed because an eligible student was waitlisted. The postgres profile stored `student_group` but did not use the repository that reads it. `JdbcUserRepository` now also runs for the postgres profile, so group eligibility uses the database row.

## Change log

| Date | Requirement | What changed |
| --- | --- | --- |
| 2026-12-17 | BR-9, SCRUM-55 | Recorded this decision table, the release-time boundaries, and the regression checks. The postgres profile now reads `users.student_group` through `JdbcUserRepository`. An eligible student was waitlisted before that, because the group was stored in PostgreSQL and never loaded. Capacity, duplicate rejection, and waiting-list order were run again and still pass. Confluence CR-01 was not edited. |

## Acceptance criteria

- One second before `reservationReleaseAt`, a student outside the reserved group cannot take a held seat.
- At `reservationReleaseAt`, and one second after it, that seat can be confirmed.
- An existing confirmed registration stays confirmed across the release instant.
- Two students outside the group cannot both confirm the last general seat.
- On PostgreSQL, one general seat is confirmed, the next student outside the group waits, and a student in the reserved group is confirmed. The confirmed count stays within capacity.
- A second active registration is still rejected. Promotion still follows queue order and does not exceed capacity.

## Traceability

| Requirement | Check | Test | Code |
| --- | --- | --- | --- |
| BR-9 held seat before release | Student outside the group waits | `ReservedCapacityTest.nonEligibleStudentCannotOccupyReservedSeatsBeforeReleaseTime` | `ReservedCapacityPolicy.canOccupySeat` |
| BR-9 release instant | Before waits; at and after confirms | `reservedSeatStaysRestrictedUntilTheReleaseInstantThenOpens` | `ReservedCapacityPolicy.isReservationActive` |
| BR-9 no overbooking | One general seat, two students outside the group | `twoNonEligibleStudentsCannotBothTakeTheLastGeneralSeat` | `RegistrationService.register` |
| BR-9 group member on PostgreSQL | Eligible student confirmed, confirmed count is 2 of capacity 2 | `ReservedCapacityPersistenceIntegrationTest` | `JdbcUserRepository` on the postgres profile |
| Existing capacity, duplicate, FIFO | Unchanged | `RegistrationServiceTest`, `RegistrationPersistenceIntegrationTest` | `RegistrationService` |

## TDD evidence

The course TDD cycle for this author is still TDD-06 (SCRUM-32), already on `main`. This card adds one smaller red/green pair for the gap the regression found.

Red: `429b8dc`, tag `tdd/SCRUM-55-red`. `ReservedCapacityPersistenceIntegrationTest` expected `CONFIRMED` for the `CS_CLUB` student and got `WAITLISTED`. The two `MATH` students were already correct, so the reserve was active and the group was not visible.

Green: `JdbcUserRepository` is active for the postgres profile. The same test then confirms the group member and keeps the confirmed count at capacity.

The release-boundary test and the two-student seat test were already green on the existing rule. They are regression checks, not a second red cycle. No refactor was needed after the profile change.
