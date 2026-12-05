# SeatWise — Test Case Catalog

Use the IDs in this document in test names, pull requests, defect reports, and the traceability matrix. The automated Java test names are descriptive; these IDs are the project-level references for the test evidence.

## A. Event creation and validation

| ID | Scenario | Input / precondition | Expected result | Technique / level |
|---|---|---|---|---|
| EVT-01 | Create valid event | Title 3–80 chars, future start, capacity 1–1000 | 201; event OPEN | EP, API integration |
| EVT-02 | Blank title | Empty or whitespace title | 400 with title field error | EP, negative API; `rejectsBlankEventTitleAndMissingStartTime` |
| EVT-03 | Title below minimum | 2 characters | 400 | BVA |
| EVT-04 | Title at minimum | 3 characters | 201 | BVA |
| EVT-05 | Title at maximum | 80 characters | 201 | BVA |
| EVT-06 | Title over maximum | 81 characters | 400 | BVA |
| EVT-07 | Capacity below minimum | 0 | 400 | BVA |
| EVT-08 | Capacity at minimum | 1 | 201 | BVA |
| EVT-09 | Capacity just above minimum | 2 | 201 | BVA |
| EVT-10 | Capacity at maximum | 1000 | 201 | BVA |
| EVT-11 | Capacity above maximum | 1001 | 400 | BVA |
| EVT-12 | Missing start date/time | Null or omitted | 400 | EP; `rejectsBlankEventTitleAndMissingStartTime` |
| EVT-13 | Past start date/time | Yesterday | 400 | EP / negative |
| EVT-14 | Retrieve unknown event | Nonexistent ID | 404 | API integration |
| EVT-15 | Close open event | Existing OPEN event | 200; status CLOSED | API integration |
| EVT-16 | Close already closed event | Existing CLOSED event | 409 | EP / negative; `rejectsClosingAnEventThatIsAlreadyClosed` |
| EVT-17 | Cancel open event | Existing OPEN event | 200; status CANCELLED | EP / state transition; `cancellingAnEventPreventsWaitlistPromotion` |

## B. Registration rules

| ID | Scenario | Input / precondition | Expected result | Technique / level |
|---|---|---|---|---|
| REG-01 | Register with free seat | OPEN future event, unique email, confirmed below capacity | 201; CONFIRMED | EP, unit + API |
| REG-02 | Register when full | OPEN future event, confirmed equals capacity | 201; WAITLISTED | BVA, decision table |
| REG-03 | Capacity one, first attendee | Capacity 1, no confirmed attendee | CONFIRMED | BVA |
| REG-04 | Capacity one, next attendee | Capacity 1, one confirmed attendee | WAITLISTED | BVA |
| REG-05 | Duplicate email | Same event and normalized email | 409 | EP, Mockito + API |
| REG-06 | Email case variation | Same email with different case | 409 | EP |
| REG-07 | Email surrounding spaces | Same email with outer spaces | 409 | EP |
| REG-08 | Blank attendee name | Empty or whitespace | 400 | EP; `rejectsBlankAttendeeNameAndEmail` |
| REG-09 | Name below minimum | One character | 400 | BVA |
| REG-10 | Name at minimum | Two characters | Accepted if other data valid | BVA |
| REG-11 | Name at maximum | 60 characters | Accepted if other data valid | BVA |
| REG-12 | Name above maximum | 61 characters | 400 | BVA |
| REG-13 | Invalid email | Missing `@` or invalid format | 400 | EP |
| REG-14 | Closed event | Event status CLOSED | 409 | Decision table, white-box |
| REG-15 | Cancelled event | Event status CANCELLED | 409 | EP, white-box |
| REG-16 | Event start time reached/passed | Event not in future | 409 | EP, white-box; `rejectsRegistrationAfterEventStartTime` |
| REG-17 | Unknown event registration | Nonexistent event ID | 404 | Negative API; `returnsNotFoundWhenRegisteringForUnknownEvent` |

## C. Cancellation and waitlist

| ID | Scenario | Input / precondition | Expected result | Technique / level |
|---|---|---|---|---|
| CAN-01 | Cancel confirmed registration | At least one waitlisted attendee; event still open and future | Cancelled attendee; earliest waitlisted attendee promoted | Integration |
| CAN-02 | Cancel confirmed registration with empty waitlist | No WAITLISTED registration | Cancelled; no promotion | Mockito unit; `cancellingConfirmedRegistrationWithEmptyWaitlistDoesNotPromoteAnyone` |
| CAN-03 | Cancel waitlisted registration | WAITLISTED registration | Cancelled; no promotion | Mockito unit |
| CAN-04 | Cancel already-cancelled registration | Status CANCELLED | 409 | EP / negative |
| CAN-05 | Cancel unknown registration | Nonexistent ID | 404 | Negative API; `returnsNotFoundWhenCancellingUnknownRegistration` |
| CAN-06 | Preserve waitlist order | Two or more waitlisted attendees with different registration times | Earliest is promoted first | Integration |
| CAN-07 | Cancel after event is no longer open | Event closed or started | Cancellation allowed; no promotion | Mockito unit; `cancellingConfirmedRegistrationAfterEventClosedDoesNotPromoteWaitlist` |
| CAN-08 | Cancel confirmed attendee after event cancellation | Event status CANCELLED | Cancelled attendee; no waitlist promotion | Integration |

## D. API and system behavior

| ID | Scenario | Expected result | Technique / level |
|---|---|---|---|
| API-01 | Create → register → fill capacity → waitlist → cancel → promote | Correct end-to-end state transitions | System/API integration |
| API-02 | Error response shape | Timestamp, status, error, message, path, field errors when applicable | API integration |
| API-03 | List events | Sorted by start time | Integration; `listsEventsInStartTimeOrder` |
| API-04 | Filter events by status | Only matching status returned | Integration; `filtersEventsByStatus` |
| API-05 | List event registrations | Registration entries sorted by registered time and ID | Integration |
| API-06 | Close event then register | Registration rejected with 409 | System/API integration |
| API-07 | Cancel event, then cancel a confirmed attendee | Existing waitlisted attendee is not promoted | System/API integration; `cancellingAnEventPreventsWaitlistPromotion` |

## Execution record

Record the actual outcome for every executed ID in `TEST_EXECUTION_REPORT_TEMPLATE.md`. Do not mark a test Passed merely because a matching test method exists; run it and inspect the result.
