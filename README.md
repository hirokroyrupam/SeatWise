# SeatWise — Campus Event Registration & Waitlist Management

SeatWise is a small, original Java web application created as a Software Verification and Testing (SVT) course project. It lets a campus organizer create events with a seat limit, lets attendees register, places additional attendees on a waitlist, and promotes the earliest waitlisted attendee when a confirmed registration is cancelled.

The application is intentionally small enough for a two-person student team to understand, but its business rules create meaningful test scenarios for JUnit, Mockito, black-box testing, white-box testing, integration testing, and API-level testing.

## 1. Features

- Create an event with a title, description, future start date/time, and capacity.
- Browse events and inspect seat and waitlist counts.
- Register an attendee using their name and email address.
- Confirm the registration while seats are available; otherwise add the attendee to the waitlist.
- Normalize emails so case and surrounding whitespace do not bypass duplicate checks.
- Retain cancelled registrations as history; the same email cannot register again for that event.
- Cancel a registration.
- Automatically promote the earliest waitlisted attendee when a confirmed attendee cancels while registration remains open.
- Close or cancel an event.
- Return structured API errors with HTTP status codes and field-level validation messages.
- Provide a basic browser interface at `/` for demonstration.

## 2. Technology

| Component | Technology |
|---|---|
| Language | Java 17 or newer |
| Build | Apache Maven |
| Web/API | Spring Boot 3.5.16, Spring MVC |
| Persistence | Spring Data JPA |
| Local database | H2 in-memory database |
| Unit/Integration testing | JUnit Jupiter 5, Spring Boot Test |
| Mocking | Mockito (provided by the Spring Boot test dependency set) |
| Coverage | JaCoCo |
| Optional mutation testing | PIT / Pitest |
| CI | GitHub Actions |

The test code uses JUnit Jupiter 5, matching the major version taught in the lab: lifecycle setup, assertions, parameterized tests, and Mockito stubbing/verification. Spring Boot 3.5.16 manages JUnit Jupiter 5.12.2 and the compatible Mockito/Spring test dependencies.

## 3. Requirements

- JDK 17 or newer installed.
- IntelliJ IDEA Community Edition.
- Maven 3.6.3 or newer. IntelliJ can also use its bundled Maven installation.
- Internet access the first time Maven downloads project dependencies.

Verify the tools in a terminal:

```bash
java -version
mvn -version
```

## 4. Run in IntelliJ IDEA Community Edition

1. Extract the project ZIP to a normal working folder, for example `C:\SVT\seatwise-svt`.
2. Open IntelliJ IDEA.
3. Select **File → Open** and choose the folder containing `pom.xml`.
4. Select **Open as Project** if IntelliJ asks.
5. Allow IntelliJ to load the Maven project and download dependencies. If it does not import automatically, open the Maven tool window and click **Reload All Maven Projects**.
6. Confirm that the Project SDK is Java 17 or newer: **File → Project Structure → Project → SDK**. Also set the Maven importer/runner JDK to the same installed JDK in **Settings → Build, Execution, Deployment → Build Tools → Maven**.
7. To run tests without a separately installed Maven, open the Maven tool window, expand **Lifecycle**, and double-click `test` or `verify`. IntelliJ Community can use its bundled Maven. The first run needs internet to download dependencies.
8. Open `SeatWiseApplication.java` and run its `main` method (or run the Maven goal `spring-boot:run`).
9. Visit `http://localhost:8080` in a browser.

The app uses an in-memory H2 database. No MySQL installation, database password, or separate server is required. Data is reset when the application stops.

### Quick browser demonstration

1. Create an event with a future date/time and a small capacity such as `2`.
2. Register three different attendee emails. The first two should show `CONFIRMED`; the third should show `WAITLISTED`.
3. Select **Show registrations** and cancel one confirmed attendee.
4. Refresh the event. The earliest waitlisted attendee should now be `CONFIRMED`.
5. Close registration and try to register another attendee. The API should reject the request with HTTP `409`.
6. For the separate event-cancellation rule, create another event, add a confirmed and waitlisted attendee, cancel the event, and then cancel the confirmed attendee. The waitlisted attendee should remain waitlisted.

These steps are a manual system-test walkthrough; record the actual observed result in the test execution report rather than assuming it passed.

## 5. Run from the terminal

Open a terminal in the project root (the folder containing `pom.xml`):

```bash
mvn clean verify
mvn spring-boot:run
```

The first command compiles the app, runs unit and integration tests, and generates the JaCoCo report. The second starts the web application. Open `http://localhost:8080`.

If Windows does not recognize `mvn`, either configure Maven on PATH or use IntelliJ's Maven tool window. To use the IDE's bundled Maven, open **Settings → Build, Execution, Deployment → Build Tools → Maven**, select the bundled Maven home, then run `clean` and `verify` from the Lifecycle panel. Do not type a command from inside the `src` folder; run it from the project root.

## 6. API quick reference

All request and response bodies use JSON.

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/events` | Create an event |
| `GET` | `/api/events` | List all events |
| `GET` | `/api/events?status=OPEN` | Filter events by status |
| `GET` | `/api/events/{eventId}` | Get an event summary |
| `PATCH` | `/api/events/{eventId}/close` | Close registration |
| `PATCH` | `/api/events/{eventId}/cancel` | Cancel an event |
| `POST` | `/api/events/{eventId}/registrations` | Register an attendee |
| `GET` | `/api/events/{eventId}/registrations` | List registrations for an event |
| `DELETE` | `/api/registrations/{registrationId}` | Cancel a registration |

### Example: create an event

```http
POST /api/events
Content-Type: application/json

{
  "title": "Software Testing Meetup",
  "description": "A student technology meetup",
  "startsAt": "2027-01-15T14:30:00",
  "capacity": 2
}
```

A successful request returns `201 Created` and an event summary including `seatsRemaining`.

### Example: register an attendee

```http
POST /api/events/1/registrations
Content-Type: application/json

{
  "attendeeName": "Asha Rahman",
  "email": "asha@example.edu"
}
```

The response contains `CONFIRMED` or `WAITLISTED`.

### Expected HTTP behavior

- `201 Created`: event or registration created.
- `200 OK`: event/list/cancellation operation completed.
- `400 Bad Request`: invalid request fields or event start time in the past.
- `404 Not Found`: event or registration does not exist.
- `409 Conflict`: duplicate registration, closed event, or already-cancelled registration.

## 7. Testing strategy

The repository separates tests by purpose:

- **Unit tests:** `RegistrationRulesTest` and `RegistrationServiceTest`. Business decisions are tested in isolation; service dependencies are mocked with Mockito.
- **Parameterized tests:** use `@ValueSource`, `@CsvSource`, `@CsvFileSource`, and `@MethodSource` so one test method can evaluate multiple inputs.
- **Integration/API tests:** `SeatWiseApiIntegrationTest` starts the Spring application and uses MockMvc with the real JPA repositories and H2 database.
- **Black-box design:** boundary-value analysis, equivalence partitions, and a decision table/tree are documented in `docs/BLACK_BOX_AND_WHITE_BOX.md`.
- **White-box design:** basis paths and cyclomatic complexity for `RegistrationRules.determineStatus()` are documented in the same file.
- **Regression:** rerun the full test suite after behavior or bug fixes.
- **Coverage:** JaCoCo reports line and branch coverage.
- **Optional mutation testing:** PIT is available through the `mutation` Maven profile.

Run tests:

```bash
mvn test
```

Run the full verification lifecycle and coverage report:

```bash
mvn clean verify
```

Open the JaCoCo report at `target/site/jacoco/index.html` after `verify`. Surefire test reports are in `target/surefire-reports/`.

Run optional mutation testing:

```bash
mvn -Pmutation test-compile org.pitest:pitest-maven:mutationCoverage
```

Open the PIT report under `target/pit-reports/`. A surviving mutant is a prompt to inspect whether the tests assert the relevant behavior; it is not automatically proof that the production code is wrong.

## 8. Project documentation

- `docs/ARCHITECTURE_AND_CODE_WALKTHROUGH.md` — package responsibilities and registration/cancellation flows.
- `docs/TEST_PLAN.md` — scope, risks, strategy, environment, entry/exit criteria, roles.
- `docs/TEST_CASE_CATALOG.md` — manual and automated test case specifications.
- `docs/BLACK_BOX_AND_WHITE_BOX.md` — EP, BVA, decision table/tree, basis path testing.
- `docs/TRACEABILITY_MATRIX.md` — requirement-to-test mapping.
- `docs/TEST_STRATEGY_MATRIX.md` — test factors against development/test phases.

## 9. Important scope and limitations

This is a course-project demonstration, not a production event platform. It intentionally does not implement user authentication, role-based authorization, email/SMS notifications, payment processing, external calendar integration, or a production database deployment. The H2 database is in-memory and is intended for local demonstration/testing. The application uses a database row lock while registering/cancelling for an event, but a full production concurrency/load test and deployment-hardening review are outside this project scope.

Cancelling an event stops new registrations and prevents waitlist promotion; existing attendee registrations remain in the event history and can still be cancelled individually.

The browser page is a lightweight demo client. The main SVT evidence is the documented test design, automated Java tests, coverage/mutation reports, CI workflow, and clear commit history.

## 10. Team contribution

Both members reviewed the full application flow, cross-checked each other's test cases, and documented the rationale behind each testing method. All reported test runs and coverage numbers reflect actual executed commands and saved outputs.
