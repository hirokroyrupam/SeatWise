package edu.seatwise.integration;

import edu.seatwise.domain.CampusEvent;
import edu.seatwise.domain.RegistrationStatus;
import edu.seatwise.domain.Registration;
import edu.seatwise.repository.EventRepository;
import edu.seatwise.repository.RegistrationRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertLinesMatch;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SeatWiseApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @ParameterizedTest
    @CsvFileSource(resources = "/testdata/event-capacity-bva.csv", numLinesToSkip = 1)
    void validatesEventCapacityBoundaryValues(int capacity, int expectedHttpStatus) throws Exception {
        String payload = eventPayload("Boundary Test Event", "Capacity validation test",
            LocalDateTime.now().plusDays(5), capacity);

        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().is(expectedHttpStatus));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "2,400", "3,201", "4,201", "79,201", "80,201", "81,400"
    })
    void validatesEventTitleBoundaryValues(int titleLength, int expectedHttpStatus) throws Exception {
        String title = "T".repeat(titleLength);
        String payload = eventPayload(title, "Title boundary test", LocalDateTime.now().plusDays(5), 5);

        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().is(expectedHttpStatus));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "1,400", "2,201", "3,201", "59,201", "60,201", "61,400"
    })
    void validatesAttendeeNameBoundaryValues(int nameLength, int expectedHttpStatus) throws Exception {
        CampusEvent event = createEvent(100);
        String name = "N".repeat(nameLength);
        String email = "person" + nameLength + "@example.edu";

        mockMvc.perform(post("/api/events/{eventId}/registrations", event.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registrationPayload(name, email)))
            .andExpect(status().is(expectedHttpStatus));
    }

    @Test
    void createsEventAndReturnsItsCapacitySummary() throws Exception {
        String payload = eventPayload("Software Testing Meetup", "A student technology meetup",
            LocalDateTime.now().plusDays(7), 25);

        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Software Testing Meetup"))
            .andExpect(jsonPath("$.capacity").value(25))
            .andExpect(jsonPath("$.seatsRemaining").value(25))
            .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void rejectsBlankEventTitleAndMissingStartTime() throws Exception {
        String blankTitle = eventPayload("   ", "Blank title", LocalDateTime.now().plusDays(5), 5);
        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(blankTitle))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.title").exists());

        String missingStart = "{\"title\":\"Valid Event Title\",\"description\":\"No date\",\"startsAt\":null,\"capacity\":5}";
        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(missingStart))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.startsAt").exists());
    }

    @Test
    void listsEventsInStartTimeOrder() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        eventRepository.saveAndFlush(new CampusEvent(
            "Later Event", "Starts later", now.plusDays(8), 10, now));
        eventRepository.saveAndFlush(new CampusEvent(
            "Earlier Event", "Starts earlier", now.plusDays(3), 10, now));

        mockMvc.perform(get("/api/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Earlier Event"))
            .andExpect(jsonPath("$[1].title").value("Later Event"));
    }

    @Test
    void filtersEventsByStatus() throws Exception {
        CampusEvent openEvent = createEvent(10);
        CampusEvent closedEvent = createEvent(10);
        mockMvc.perform(patch("/api/events/{eventId}/close", closedEvent.getId()))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/events").param("status", "CLOSED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(closedEvent.getId().intValue()));

        mockMvc.perform(get("/api/events").param("status", "OPEN"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(openEvent.getId().intValue()));
    }

    @Test
    void rejectsEventWithPastStartTime() throws Exception {
        String payload = eventPayload("Past Event", "Should be rejected",
            LocalDateTime.now().minusDays(1), 10);

        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Event start time must be in the future"));
    }

    @Test
    void registrationWorkflowWaitlistsThenPromotesAfterCancellation() throws Exception {
        CampusEvent event = createEvent(2);
        Long eventId = event.getId();

        long firstId = register(eventId, "Asha Rahman", "asha@example.edu", "CONFIRMED");
        register(eventId, "Bristi Das", "bristi@example.edu", "CONFIRMED");
        long thirdId = register(eventId, "Chayan Roy", "chayan@example.edu", "WAITLISTED");
        long fourthId = register(eventId, "Deepak Sen", "deepak@example.edu", "WAITLISTED");

        mockMvc.perform(delete("/api/registrations/{registrationId}", firstId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value(
                "Registration cancelled and the earliest waitlisted attendee was promoted"));

        assertEquals(RegistrationStatus.CONFIRMED,
            registrationRepository.findById(thirdId).orElseThrow().getStatus());
        assertEquals(RegistrationStatus.WAITLISTED,
            registrationRepository.findById(fourthId).orElseThrow().getStatus());
        assertNotNull(registrationRepository.findById(firstId).orElseThrow().getCancelledAt());

        mockMvc.perform(get("/api/events/{eventId}/registrations", eventId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[2].status").value("CONFIRMED"))
            .andExpect(jsonPath("$[3].status").value("WAITLISTED"));

        List<String> attendeeNames = registrationRepository
            .findByEvent_IdOrderByRegisteredAtAscIdAsc(eventId).stream()
            .map(Registration::getAttendeeName).toList();
        assertLinesMatch(List.of("Asha Rahman", "Bristi Das", "Chayan Roy", "Deepak Sen"), attendeeNames);
    }

    @Test
    void rejectsDuplicateEmailEvenWhenCaseAndWhitespaceDiffer() throws Exception {
        CampusEvent event = createEvent(5);
        register(event.getId(), "Dana Ahmed", "dana@example.edu", "CONFIRMED");

        String payload = "{\"attendeeName\":\"Dana Ahmed\",\"email\":\"  DANA@EXAMPLE.EDU  \"}";
        mockMvc.perform(post("/api/events/{eventId}/registrations", event.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(
                "This email is already registered for this event"));
    }

    @Test
    void closingAnEventPreventsFurtherRegistration() throws Exception {
        CampusEvent event = createEvent(5);
        mockMvc.perform(patch("/api/events/{eventId}/close", event.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CLOSED"));

        String payload = registrationPayload("Evan Student", "evan@example.edu");
        mockMvc.perform(post("/api/events/{eventId}/registrations", event.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isConflict());
    }

    @Test
    void rejectsClosingAnEventThatIsAlreadyClosed() throws Exception {
        CampusEvent event = createEvent(5);
        mockMvc.perform(patch("/api/events/{eventId}/close", event.getId()))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/events/{eventId}/close", event.getId()))
            .andExpect(status().isConflict());
    }

    @Test
    void rejectsCancellingAnEventThatIsAlreadyClosed() throws Exception {
        CampusEvent event = createEvent(5);
        mockMvc.perform(patch("/api/events/{eventId}/close", event.getId()))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/events/{eventId}/cancel", event.getId()))
            .andExpect(status().isConflict());
    }

    @Test
    void returnsNotFoundWhenRegisteringForUnknownEvent() throws Exception {
        mockMvc.perform(post("/api/events/{eventId}/registrations", 999999L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(registrationPayload("Missing Event User", "missing@example.edu")))
            .andExpect(status().isNotFound());
    }

    @Test
    void cancellingAnEventPreventsWaitlistPromotion() throws Exception {
        CampusEvent event = createEvent(1);
        long confirmedId = register(event.getId(), "First Attendee", "first-cancel@example.edu", "CONFIRMED");
        long waitlistedId = register(event.getId(), "Second Attendee", "second-cancel@example.edu", "WAITLISTED");

        mockMvc.perform(patch("/api/events/{eventId}/cancel", event.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(post("/api/events/{eventId}/registrations", event.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registrationPayload("Late Attendee", "late-event@example.edu")))
            .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/registrations/{registrationId}", confirmedId))
            .andExpect(status().isOk());

        assertEquals(RegistrationStatus.WAITLISTED,
            registrationRepository.findById(waitlistedId).orElseThrow().getStatus());
    }

    @Test
    void returnsStructuredValidationErrorsForInvalidAttendee() throws Exception {
        CampusEvent event = createEvent(5);
        String payload = registrationPayload("A", "not-an-email");

        mockMvc.perform(post("/api/events/{eventId}/registrations", event.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.attendeeName").exists())
            .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void returnsNotFoundWhenCancellingUnknownRegistration() throws Exception {
        mockMvc.perform(delete("/api/registrations/{registrationId}", 999999L))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void rejectsBlankAttendeeNameAndEmail() throws Exception {
        CampusEvent event = createEvent(5);
        mockMvc.perform(post("/api/events/{eventId}/registrations", event.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registrationPayload("   ", "   ")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.attendeeName").exists())
            .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void returnsNotFoundForUnknownEvent() throws Exception {
        mockMvc.perform(get("/api/events/{eventId}", 999999L))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    private String eventPayload(String title, String description, LocalDateTime startsAt, int capacity) {
        return "{\"title\":\"" + title + "\",\"description\":\"" + description
            + "\",\"startsAt\":\"" + startsAt + "\",\"capacity\":" + capacity + "}";
    }

    private String registrationPayload(String name, String email) {
        return "{\"attendeeName\":\"" + name + "\",\"email\":\"" + email + "\"}";
    }

    private CampusEvent createEvent(int capacity) {
        return eventRepository.saveAndFlush(new CampusEvent(
            "Integration Test Event", "Created by test fixture",
            LocalDateTime.now().plusDays(10), capacity, LocalDateTime.now()
        ));
    }

    private long register(Long eventId, String name, String email, String expectedStatus) throws Exception {
        String payload = registrationPayload(name, email);
        mockMvc.perform(post("/api/events/{eventId}/registrations", eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value(expectedStatus));
        var registrations = registrationRepository.findByEvent_IdOrderByRegisteredAtAscIdAsc(eventId);
        return registrations.get(registrations.size() - 1).getId();
    }
}
