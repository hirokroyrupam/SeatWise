# SeatWise — Black-Box and White-Box Test Design

This document records test design techniques used in the SVT course. It is intentionally tied to actual SeatWise rules and code.

## 1. Equivalence Partitioning (EP)

Equivalence partitioning divides an input domain into groups expected to behave similarly. One or more representative values are selected from each partition.

### Event capacity

The requirement is `1 <= capacity <= 1000`.

| Partition | Values | Representative | Expected result |
|---|---:|---:|---|
| Invalid: below range | capacity < 1 | 0 | Reject with 400 |
| Valid: within range | 1–1000 | 25 | Accept with 201 |
| Invalid: above range | capacity > 1000 | 1001 | Reject with 400 |

### Attendee email

| Partition | Representative | Expected result |
|---|---|---|
| Missing/blank | `"   "` | Reject with 400 |
| Invalid format | `not-an-email` | Reject with 400 |
| Valid, normalized | `Alice@Example.edu` | Normalize to `alice@example.edu` |
| Duplicate after normalization | ` ALICE@example.edu ` after an existing `alice@example.edu` | Reject with 409 |

### Event registration state

| Partition | Representative state | Expected result |
|---|---|---|
| Registration open and future | OPEN, start time in future | Continue with duplicate and seat checks |
| Registration closed | CLOSED | Reject with 409 |
| Event cancelled | CANCELLED | Reject with 409 |
| Event already started | OPEN but start time not in future | Reject with 409 |

## 2. Boundary Value Analysis (BVA)

BVA concentrates on values at, immediately below, and immediately above a limit because defects often occur at boundaries.

### Capacity boundary values

| Boundary | Below | At | Above |
|---|---:|---:|---:|
| Minimum 1 | 0 — invalid | 1 — valid | 2 — valid |
| Maximum 1000 | 999 — valid | 1000 — valid | 1001 — invalid |

The automated test data is stored in `src/test/resources/testdata/event-capacity-bva.csv` and executed by the parameterized API test `validatesEventCapacityBoundaryValues`.

### Event title boundary values

The title must contain between 3 and 80 characters:

| Boundary | Below | At | Above |
|---|---:|---:|---:|
| Minimum 3 | 2 — invalid | 3 — valid | 4 — valid |
| Maximum 80 | 79 — valid | 80 — valid | 81 — invalid |

These cases are exercised by `validatesEventTitleBoundaryValues` using `@CsvSource`.

### Attendee name boundary values

The name must contain between 2 and 60 characters:

| Boundary | Below | At | Above |
|---|---:|---:|---:|
| Minimum 2 | 1 — invalid | 2 — valid | 3 — valid |
| Maximum 60 | 59 — valid | 60 — valid | 61 — invalid |

The `@Size` constraint on `RegisterAttendeeRequest.attendeeName` enforces this range. The cases are exercised by `validatesAttendeeNameBoundaryValues`.

## 3. Decision table

The registration decision depends on three conditions:

- C1: Is registration open and is the event in the future?
- C2: Is this email already registered for the event?
- C3: Are confirmed registrations below event capacity?

| Rule | C1: Open? | C2: Duplicate? | C3: Seat available? | Action |
|---|---|---|---|---|
| R1 | No | — | — | Reject: registration closed (409) |
| R2 | Yes | Yes | — | Reject: duplicate (409) |
| R3 | Yes | No | Yes | Create CONFIRMED registration (201) |
| R4 | Yes | No | No | Create WAITLISTED registration (201) |

`RegistrationRules.determineStatus()` implements these rules in this order. Its unit tests cover R1–R4.

## 4. Decision tree

```mermaid
flowchart TD
    A[Registration request] --> B{Event open and future?}
    B -- No --> X[Reject: 409 closed]
    B -- Yes --> C{Email already registered?}
    C -- Yes --> Y[Reject: 409 duplicate]
    C -- No --> D{Confirmed count < capacity?}
    D -- Yes --> E[Create CONFIRMED]
    D -- No --> F[Create WAITLISTED]
```

## 5. White-box basis path testing

### Method under test

`RegistrationRules.determineStatus(boolean eventOpen, boolean duplicate, long confirmedCount, int capacity)`.

The method contains three decision points:

1. `if (!eventOpen)`
2. `if (duplicate)`
3. `if (confirmedCount < capacity)`

### Cyclomatic complexity

Using the decision-node method for a single connected control-flow graph:

`V(G) = D + 1 = 3 + 1 = 4`

Therefore, four linearly independent paths are needed for a basis set.

### Basis path set

| Path | Event open | Duplicate | Seat comparison | Expected outcome | Test evidence |
|---|---|---|---|---|---|
| P1 | No | Not evaluated for outcome | Not evaluated | Closed-event exception | `rejectsClosedEventsAndDuplicateRegistrations` |
| P2 | Yes | Yes | Not evaluated for outcome | Duplicate exception | `rejectsClosedEventsAndDuplicateRegistrations` |
| P3 | Yes | No | confirmed < capacity | CONFIRMED | `choosesConfirmedOrWaitlistedAtSeatBoundary` |
| P4 | Yes | No | confirmed >= capacity | WAITLISTED | `choosesConfirmedOrWaitlistedAtSeatBoundary` |

P1 and P2 prove that the early rejection branches are executed. P3 and P4 exercise both outcomes of the final decision. `@CsvSource` and `@CsvFileSource` add multiple values around the capacity boundary without duplicating test method logic.

### Control-flow sketch

```mermaid
flowchart TD
    S([Start]) --> A{eventOpen?}
    A -- No --> E1[Throw closed conflict]
    A -- Yes --> B{duplicate?}
    B -- Yes --> E2[Throw duplicate conflict]
    B -- No --> C{confirmedCount < capacity?}
    C -- Yes --> D[Return CONFIRMED]
    C -- No --> W[Return WAITLISTED]
    E1 --> X([End])
    E2 --> X
    D --> X
    W --> X
```

## 6. What coverage does and does not prove

- **Line coverage** indicates which executable lines ran.
- **Branch coverage** indicates whether decision outcomes ran.
- **Basis path design** selects independent control-flow paths for the target method.
- **Mutation testing** deliberately changes selected code and checks whether the test suite detects the changed behavior.

None of these alone proves complete correctness. They complement requirement-based tests and negative input tests.
