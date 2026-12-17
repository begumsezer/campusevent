# TDD Evidence – Registration Eligibility

**Project:** Campus Event Registration & Waiting List

**Developer:** Buse Demirbaş

**Sprint:** Sprint 1

**Related backlog items:** B08 (SCRUM-31), B13 (SCRUM-36)

**Testing framework:** Vitest

## Reproduction with separate commits

This TDD-02 exercise reproduces the deadline rule on a separate branch after
the original Sprint 1 work. The original screenshots below document the
earlier exercise.

- Red (517231e): Removed the deadline condition on the exercise branch. The new
  boundary test returned true at the deadline while the event was still upcoming.
- Green (af67b74): Restored the deadline comparison. All seven registration
  eligibility tests passed.
- Refactor: Named the parsed deadline and the deadline comparison without changing
  the behavior. The regression test checks 1 ms before, at, and 1 ms after the deadline.

## 1. Objective

Ensure that students cannot register for an event
after its registration deadline.

## 2. Red Phase

A unit test was written before implementing
the registration deadline validation logic.

The initial function always returned true.

- Expected result: false
- Actual result: true
- Test result: 1 failed

![Red Phase](TDD-01-RED.png)

## 3. Green Phase

The registration deadline validation logic
was implemented by comparing the current time
with the registration deadline.

- Expected result: false
- Actual result: false
- Test result: 1 passed

![Green Phase](TDD-02-GREEN.png)

## 4. Refactor Phase

The implementation was refactored using meaningful
variable names: currentTime and deadlineTime.

The behavior of the function remained unchanged.

- Test result: 1 passed

![Refactor Phase](TDD-03-REFACTOR.png)

## 5. Registration Eligibility Tests

Six registration eligibility scenarios were tested:

- Registration after the deadline
- Registration before the deadline
- Registration exactly at the deadline
- Registration after the event starts
- Registration for draft events
- Registration for cancelled events

All six tests passed.

![Registration Tests](TDD-04-ALL-TESTS-PASSED.png)

## 6. Additional Unit Tests

Additional tests were implemented for event capacity
and upcoming event filtering.

| Test Group                   | Passed | Failed |
| ---------------------------- | -----: | -----: |
| Registration eligibility     |      6 |      0 |
| Event capacity and filtering |      9 |      0 |
| Total                        |     15 |      0 |

![Unit Tests](ALL-UNIT-TESTS-PASSED.png)

After integration into the shared repository,
an additional login rendering test was included.

Final test result: 16 passed, 0 failed.

## 7. Frontend Integration

The tested utility functions were integrated into:

- EventCard.tsx
- EventDetailPage.tsx
- EventListPage.tsx

Registration buttons are displayed according to
event capacity and registration eligibility.

## 8. Build Verification

The production build was completed successfully
in the shared repository.

- Command: npm run build
- Build errors: 0
- Build duration: 525 ms

![Build Success](BUILD-SUCCESS.png)

## 9. Continuous Integration

Pull Request: #4

- CI checks: 2/2 passed
- Merge conflicts: None

## 10. Current Limitations

- The frontend currently uses mock event data.
- Registration and waiting list operations are simulated.
- Backend integration is pending.
- Registration deadline boundary rules must be
  aligned with the backend implementation.

## 11. Conclusion

The Red–Green–Refactor cycle was successfully completed.
All 16 tests passed in the shared repository.
The production build and CI checks were successful.
