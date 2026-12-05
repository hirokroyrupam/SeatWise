# SeatWise — Architecture and Code Walkthrough

This guide is meant to help both team members explain the application without treating it as a black box.

## 1. Layered architecture

```mermaid
flowchart TD
    UI[Browser demo / HTTP client] --> C[REST Controllers]
    C --> V[Request validation]
    C --> S[Service layer]
    S --> R[RegistrationRules]
    S --> RP[Spring Data repositories]
    RP --> DB[(H2 database)]
    C --> EH[Global exception handler]
    EH --> OUT[Consistent JSON error response]
```

### Main packages

| Package | Responsibility |
|---|---|
| `controller` | Maps HTTP requests to service operations and chooses response status codes |
| `dto.request` | Defines and validates incoming JSON data |
| `dto.response` | Defines the public JSON response shape |
| `domain` | JPA entities and event/registration status enums |
| `repository` | Database queries and event/registration row locking |
| `service` | Application workflow and business rules |
| `exception` | Domain exceptions and consistent HTTP error mapping |
| `config` | Shared application services such as the injectable clock |

## 2. Registration workflow — explain this carefully

1. `RegistrationController.register()` receives `eventId` and a validated `RegisterAttendeeRequest`.
2. `RegistrationService.register()` begins a transaction and loads the event using `findByIdForUpdate()`.
3. The attendee email is trimmed and converted to lowercase by `RegistrationRules.normalizeEmail()`.
4. The service asks the repository whether this normalized email already exists for the event.
5. It counts registrations whose status is `CONFIRMED`.
6. `CampusEvent.isRegistrationOpenAt()` evaluates the event status and start time.
7. `RegistrationRules.determineStatus()` applies the decision order:
   - closed or started event → conflict;
   - duplicate attendee → conflict;
   - fewer confirmed registrations than capacity → `CONFIRMED`;
   - otherwise → `WAITLISTED`.
8. The new registration is saved and converted to a response DTO.

The order matters. A duplicate must not create a second row, and a full event must not exceed its confirmed-seat capacity.

## 3. Cancellation and promotion workflow

1. `RegistrationService.cancel()` first reads the registration's event ID, then locks the event row.
2. It locks and reloads the registration row after obtaining the event lock, so a concurrent cancellation cannot act on stale status.
3. It rejects a registration that is already cancelled.
4. The selected registration changes to `CANCELLED` and receives a cancellation timestamp.
5. If the cancelled registration was confirmed and the event is still open and in the future, the service asks for the first waitlisted attendee ordered by registration time and ID.
6. If one exists, that attendee changes from `WAITLISTED` to `CONFIRMED`.
7. Both entity changes are saved in the same transaction.

A cancellation after an event is closed, cancelled, or already started does not trigger waitlist promotion.

## 4. Why these design choices help testing

| Design choice | Testing benefit |
|---|---|
| `RegistrationRules` is a separate class | The decision logic can be unit-tested directly and mapped to basis paths |
| Constructor injection | Mockito can replace repositories and clock dependencies in service unit tests |
| `Clock` is injected | Time-dependent logic can be deterministic in unit tests instead of relying on the real clock |
| DTOs are separate from entities | API validation and response contracts can be tested without exposing persistence objects |
| Repository interfaces | Unit tests can mock data access; integration tests can use the actual H2-backed repository |
| H2 in-memory DB | Integration tests run without installing or configuring an external database |
| Global exception handler | Tests can assert predictable 400, 404, and 409 error responses |
| Event and registration row locks | Register, close, cancel-event, and cancel-registration operations use a consistent event-first lock order; full load testing is still out of scope |

## 5. Test classes and their responsibilities

### `RegistrationRulesTest`

Tests pure decision logic. It demonstrates `@ValueSource`, `@CsvSource`, `@CsvFileSource`, `@MethodSource`, `assertThrows`, `assertEquals`, and `assertTimeout`.

### `RegistrationServiceTest`

Tests service orchestration in isolation. `@Mock` replaces repositories and `Clock`; `@Spy` keeps the real rules component; `@InjectMocks` constructs the service. `when(...).thenReturn(...)` controls repository responses, and `verify(...)` checks interactions.

### `SeatWiseApiIntegrationTest`

Starts the real Spring application, sends HTTP requests through MockMvc, and uses the real H2-backed repositories. It covers API validation, capacity boundaries, duplicate prevention, event state changes, and the registration/cancellation/waitlist workflow.

## 6. Suggested explanation split

Member A can initially lead the event/API and persistence walkthrough. Member B can initially lead the rule design, test catalog, test suite, coverage, and black-box/white-box explanation. Both members should then switch roles and explain the opposite area. A viva question about a service method should be answerable by either member.
