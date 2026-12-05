# SeatWise — Requirement Traceability Matrix

| Requirement ID | Requirement | Design reference | Test IDs / automated evidence |
|---|---|---|---|
| REQ-01 | Create event with valid title, future start, and capacity 1–1000 | EP + BVA | EVT-01–EVT-13; `validatesEventCapacityBoundaryValues`; `createsEventAndReturnsItsCapacitySummary` |
| REQ-02 | Retrieve and list events | API behavior | EVT-14; API-03; `listsEventsInStartTimeOrder`; `filtersEventsByStatus`; `returnsNotFoundForUnknownEvent` |
| REQ-03 | Close or cancel an open event | EP / state transition | EVT-15–EVT-17; API-06–API-07; `closingAnEventPreventsFurtherRegistration`; `cancellingAnEventPreventsWaitlistPromotion`; repeated-transition rejection tests |
| REQ-04 | Validate attendee name and email | EP + BVA | REG-08–REG-13; `returnsStructuredValidationErrorsForInvalidAttendee` |
| REQ-05 | Normalize email before duplicate check | EP | REG-05–REG-07; `normalizesEmailWithoutCaseOrWhitespaceDifferences`; `rejectsDuplicateEmailEvenWhenCaseAndWhitespaceDiffer` |
| REQ-06 | Confirm while seats are available | Decision table / basis paths | REG-01, REG-03; `registersAttendeeAsConfirmedWhenASeatIsAvailable`; `choosesConfirmedOrWaitlistedAtSeatBoundary` |
| REQ-07 | Waitlist when capacity is full | BVA + decision table / basis paths | REG-02, REG-04; `registersAttendeeAsWaitlistedWhenAllSeatsAreTaken`; `choosesConfirmedOrWaitlistedAtSeatBoundary` |
| REQ-08 | Reject registrations for closed, cancelled, or started events | EP + decision table | REG-14–REG-16; `delegatesClosedEventDecisionAndDoesNotSaveRegistration`; decision-rule tests |
| REQ-09 | Cancel an existing registration | State transition | CAN-02–CAN-05, CAN-08; cancellation unit tests; `returnsNotFoundWhenCancellingUnknownRegistration` |
| REQ-10 | Promote the earliest waitlisted attendee after eligible cancellation | Ordering + integration | CAN-01, CAN-06–CAN-07; `cancellingConfirmedRegistrationPromotesOldestWaitlistedAttendee`; `registrationWorkflowWaitlistsThenPromotesAfterCancellation` |
| REQ-11 | Return structured HTTP errors | API contract | API-02; validation, unknown-event, duplicate, and closed-event tests |
| REQ-12 | Preserve behavior after code changes | Regression | Full `mvn clean verify` workflow and GitHub Actions CI |
