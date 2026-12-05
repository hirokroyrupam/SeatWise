# SeatWise — Software Test Plan

## 1. Purpose

This document defines the testing scope, test strategy, resources, responsibilities, risks, and completion criteria for SeatWise. It follows the course's STLC framing: test planning, test design, test execution, and post-execution review.

## 2. Objectives

1. Verify that event creation and attendee registration follow the stated rules.
2. Detect invalid-input, duplicate-registration, capacity-boundary, and cancellation/promotion defects.
3. Verify interactions among the controller, service, repository, and H2 persistence layers.
4. Exercise the main decision branches in the registration workflow.
5. Maintain repeatable automated tests and an auditable record of results.

## 3. Scope

### In scope

- Event title, date/time, and capacity validation.
- Event listing, filtering, retrieval, and closing.
- Registration request validation and email normalization.
- Duplicate-registration prevention.
- Confirmed-versus-waitlisted allocation.
- Cancellation and chronological waitlist promotion.
- HTTP status codes and structured error responses.
- JPA persistence and repository interaction.
- Unit, integration/API, black-box, and white-box test design.
- Regression execution, code coverage, optional mutation testing, and CI.

### Out of scope

- Authentication, roles, and access control.
- Email/SMS delivery and payment processing.
- External calendar services.
- Production database deployment and backup/recovery.
- Browser compatibility/accessibility certification.
- Production-scale performance/load testing.

## 4. Quality risks and priorities

| Risk ID | Risk | Impact | Priority | Planned response |
|---|---|---|---|---|
| R-01 | More confirmed registrations than event capacity | Critical | High | Unit tests for decision paths; H2 API workflow tests; event row lock |
| R-02 | Duplicate email registers twice | Major | High | Email normalization, repository verification, database unique constraint, duplicate API test |
| R-03 | Waitlist promoted out of order or duplicate cancellation acts on stale state | Major | High | Ordered repository query, event-first locking, registration-row lock, and cancellation integration test |
| R-04 | Invalid capacity accepted | Major | High | BVA around 1 and 1000; Bean Validation; CSV-driven API tests |
| R-05 | Closed/past event accepts registrations | Major | High | Decision path tests and API tests |
| R-06 | Wrong HTTP response hides failure cause | Medium | Medium | Controller/API tests for 400, 404, and 409 responses |
| R-07 | Unit tests accidentally depend on H2 or network | Medium | Medium | Mockito isolation for service unit tests |

## 5. Test levels and techniques

| Level / technique | Target | Tools / evidence |
|---|---|---|
| Unit | RegistrationRules and RegistrationService | JUnit Jupiter, Mockito |
| Integration | Controller + service + repository + H2 | Spring Boot Test, MockMvc, H2 |
| System/API | Complete main event-registration workflows through HTTP endpoints | MockMvc tests; manual browser/API walkthrough |
| Black-box | Valid/invalid input classes, limits, combinations | EP, BVA, decision table/tree |
| White-box | Registration decision logic | Basis path testing, cyclomatic complexity, JaCoCo branch coverage |
| Regression | All previously passing automated scenarios | `mvn clean verify` on changes and pull requests |
| Extended quality check | Whether tests detect seeded logic changes | PIT mutation testing (optional) |

## 6. Test environment

- OS: Windows 10/11 or a compatible development environment.
- JDK: 17 or newer.
- IDE: IntelliJ IDEA Community Edition.
- Build: Maven.
- Framework: Spring Boot 3.5.16.
- Database: H2 in-memory.
- Test frameworks: JUnit Jupiter and Mockito via Spring Boot's managed test dependencies.
- Coverage: JaCoCo.
- CI: GitHub Actions with Java 17.

No external database or third-party API is required.

## 7. Test data

- Event capacity limits: 1 and 1000 are valid; 0 and 1001 are invalid.
- Seat states: 0 confirmed, capacity minus one confirmed, exactly capacity confirmed, and above capacity as a defensive rule case.
- Registration identities: same email, different casing, and surrounding whitespace.
- Event states: OPEN, CLOSED, CANCELLED; past and future start times.
- Attendee values: blank, one character, minimum valid length, maximum valid length, and over maximum.

## 8. Entry criteria

- Maven project imports successfully.
- JDK is configured.
- Dependencies can be resolved.
- Main source code compiles.
- H2 test configuration loads.
- Test data files are available under `src/test/resources`.

## 9. Exit criteria

- All mandatory automated tests pass.
- No unresolved Critical or Major defect remains in an in-scope workflow.
- Every requirement in the traceability matrix has at least one associated test.
- Unit and integration results are recorded.
- JaCoCo line and branch results are reviewed, not merely copied as a percentage.
- Known limitations and any untested scenarios are disclosed.
- README and test documents match the final implementation.

A coverage percentage is not, by itself, proof of correctness. Review branch coverage, assertions, negative tests, and mutation results as supporting evidence.

## 10. Responsibilities

| Role | Responsibilities |
|---|---|
| 1. Hirok Roy (242-134-022) — application/integration lead | Event and registration API, persistence flow, integration/API tests, CI review |
| 2. Marzan Husain (242-134-010)  — testing/design lead | Test plan, black-box/white-box artifacts, unit/Mockito tests, coverage/mutation review |
| Both | Review each other's work, reproduce failures, maintain README, explain all tested code and decisions |

Roles are initial ownership, not knowledge silos. Both members must understand the full application and test suite.

## 11. Defect reporting

For each discovered defect, record: defect ID, date, affected requirement, severity, preconditions, reproduction steps, input, expected result, actual result, evidence, root cause, fix commit, and regression test ID. Re-test after a fix and mark it verified only when the regression test passes.
