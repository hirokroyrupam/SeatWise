package edu.seatwise.service;

import edu.seatwise.domain.CampusEvent;
import edu.seatwise.domain.Registration;
import edu.seatwise.domain.RegistrationStatus;
import edu.seatwise.dto.request.RegisterAttendeeRequest;
import edu.seatwise.dto.response.CancellationResponse;
import edu.seatwise.dto.response.RegistrationResponse;
import edu.seatwise.exception.ConflictException;
import edu.seatwise.exception.ResourceNotFoundException;
import edu.seatwise.repository.EventRepository;
import edu.seatwise.repository.RegistrationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 10, 10, 0);

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Spy
    private RegistrationRules registrationRules = new RegistrationRules();

    @Mock
    private Clock clock;

    @InjectMocks
    private RegistrationService registrationService;

    @BeforeEach
    void setUpClock() {
        lenient().when(clock.instant()).thenReturn(NOW.toInstant(ZoneOffset.UTC));
        lenient().when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @Test
    void registersAttendeeAsConfirmedWhenASeatIsAvailable() {
        CampusEvent event = openEvent(7L, 2);
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(event));
        when(registrationRepository.existsByEvent_IdAndNormalizedEmail(7L, "alice@example.edu"))
            .thenReturn(false);
        when(registrationRepository.countByEvent_IdAndStatus(7L, RegistrationStatus.CONFIRMED))
            .thenReturn(1L);
        when(registrationRepository.save(any(Registration.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationResponse response = registrationService.register(7L,
            new RegisterAttendeeRequest(" Alice Example ", " ALICE@EXAMPLE.EDU "));

        assertEquals("Alice Example", response.attendeeName());
        assertEquals("alice@example.edu", response.email());
        assertEquals(RegistrationStatus.CONFIRMED, response.status());
        verify(registrationRepository).save(any(Registration.class));
        verify(registrationRules).determineStatus(true, false, 1L, 2);
    }

    @Test
    void registersAttendeeAsWaitlistedWhenAllSeatsAreTaken() {
        CampusEvent event = openEvent(8L, 1);
        when(eventRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(event));
        when(registrationRepository.existsByEvent_IdAndNormalizedEmail(8L, "bob@example.edu"))
            .thenReturn(false);
        when(registrationRepository.countByEvent_IdAndStatus(8L, RegistrationStatus.CONFIRMED))
            .thenReturn(1L);
        when(registrationRepository.save(any(Registration.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationResponse response = registrationService.register(8L,
            new RegisterAttendeeRequest("Bob Student", "bob@example.edu"));

        assertEquals(RegistrationStatus.WAITLISTED, response.status());
        verify(registrationRepository).save(any(Registration.class));
        verify(registrationRules).determineStatus(true, false, 1L, 1);
    }

    @Test
    void doesNotSaveWhenEventDoesNotExist() {
        when(eventRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> registrationService.register(404L,
            new RegisterAttendeeRequest("Alice Example", "alice@example.edu")));

        verify(registrationRepository, never()).save(any(Registration.class));
    }

    @Test
    void delegatesClosedEventDecisionAndDoesNotSaveRegistration() {
        CampusEvent event = openEvent(9L, 3);
        event.close();
        when(eventRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(event));
        when(registrationRepository.existsByEvent_IdAndNormalizedEmail(9L, "cara@example.edu"))
            .thenReturn(false);
        when(registrationRepository.countByEvent_IdAndStatus(9L, RegistrationStatus.CONFIRMED))
            .thenReturn(0L);
        assertThrows(ConflictException.class, () -> registrationService.register(9L,
            new RegisterAttendeeRequest("Cara Student", "cara@example.edu")));
        verify(registrationRepository, never()).save(any(Registration.class));
        verify(registrationRules).determineStatus(false, false, 0L, 3);
    }

    @Test
    void rejectsRegistrationAfterEventStartTime() {
        CampusEvent event = new CampusEvent("Started Event", "Testing fixture",
            NOW.minusMinutes(1), 2, NOW.minusDays(2));
        ReflectionTestUtils.setField(event, "id", 13L);
        when(eventRepository.findByIdForUpdate(13L)).thenReturn(Optional.of(event));
        when(registrationRepository.existsByEvent_IdAndNormalizedEmail(13L, "late@example.edu"))
            .thenReturn(false);
        when(registrationRepository.countByEvent_IdAndStatus(13L, RegistrationStatus.CONFIRMED))
            .thenReturn(0L);

        assertThrows(ConflictException.class, () -> registrationService.register(13L,
            new RegisterAttendeeRequest("Late Attendee", "late@example.edu")));

        verify(registrationRules).determineStatus(false, false, 0L, 2);
        verify(registrationRepository, never()).save(any(Registration.class));
    }

    @Test
    void cancellingConfirmedRegistrationPromotesOldestWaitlistedAttendee() {
        CampusEvent event = openEvent(10L, 1);
        Registration confirmed = new Registration(event, "First Attendee", "first@example.edu",
            RegistrationStatus.CONFIRMED, NOW.minusHours(2));
        Registration waiting = new Registration(event, "Second Attendee", "second@example.edu",
            RegistrationStatus.WAITLISTED, NOW.minusHours(1));
        ReflectionTestUtils.setField(confirmed, "id", 100L);
        ReflectionTestUtils.setField(waiting, "id", 101L);
        when(registrationRepository.findEventIdByRegistrationId(100L)).thenReturn(Optional.of(10L));
        when(registrationRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(confirmed));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(registrationRepository.findFirstByEvent_IdAndStatusOrderByRegisteredAtAscIdAsc(
            10L, RegistrationStatus.WAITLISTED)).thenReturn(Optional.of(waiting));
        when(registrationRepository.save(any(Registration.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        CancellationResponse response = registrationService.cancel(100L);

        assertEquals(RegistrationStatus.CANCELLED, confirmed.getStatus());
        assertEquals(RegistrationStatus.CONFIRMED, waiting.getStatus());
        assertNotNull(response.message());
        assertTrue(response.message().contains("promoted"));
        verify(registrationRepository).save(waiting);
        verify(registrationRepository).save(confirmed);
    }

    @Test
    void cancellingConfirmedRegistrationAfterEventClosedDoesNotPromoteWaitlist() {
        CampusEvent event = openEvent(15L, 1);
        event.close();
        Registration confirmed = new Registration(event, "Confirmed Attendee", "confirmed@example.edu",
            RegistrationStatus.CONFIRMED, NOW.minusHours(2));
        ReflectionTestUtils.setField(confirmed, "id", 105L);
        when(registrationRepository.findEventIdByRegistrationId(105L)).thenReturn(Optional.of(15L));
        when(registrationRepository.findByIdForUpdate(105L)).thenReturn(Optional.of(confirmed));
        when(eventRepository.findByIdForUpdate(15L)).thenReturn(Optional.of(event));
        when(registrationRepository.save(any(Registration.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        CancellationResponse response = registrationService.cancel(105L);

        assertEquals(RegistrationStatus.CANCELLED, confirmed.getStatus());
        assertNull(response.promotedRegistrationId());
        verify(registrationRepository, never()).findFirstByEvent_IdAndStatusOrderByRegisteredAtAscIdAsc(
            any(), any()
        );
    }

    @Test
    void cancellingConfirmedRegistrationWithEmptyWaitlistDoesNotPromoteAnyone() {
        CampusEvent event = openEvent(14L, 1);
        Registration confirmed = new Registration(event, "Only Attendee", "only@example.edu",
            RegistrationStatus.CONFIRMED, NOW.minusHours(2));
        ReflectionTestUtils.setField(confirmed, "id", 104L);
        when(registrationRepository.findEventIdByRegistrationId(104L)).thenReturn(Optional.of(14L));
        when(registrationRepository.findByIdForUpdate(104L)).thenReturn(Optional.of(confirmed));
        when(eventRepository.findByIdForUpdate(14L)).thenReturn(Optional.of(event));
        when(registrationRepository.findFirstByEvent_IdAndStatusOrderByRegisteredAtAscIdAsc(
            14L, RegistrationStatus.WAITLISTED)).thenReturn(Optional.empty());
        when(registrationRepository.save(any(Registration.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        CancellationResponse response = registrationService.cancel(104L);

        assertEquals(RegistrationStatus.CANCELLED, confirmed.getStatus());
        assertNull(response.promotedRegistrationId());
        assertEquals("Registration cancelled", response.message());
        verify(registrationRepository).save(confirmed);
    }

    @Test
    void cancellingWaitlistedRegistrationDoesNotPromoteAnotherAttendee() {
        CampusEvent event = openEvent(11L, 1);
        Registration waiting = new Registration(event, "Waiting Attendee", "waiting@example.edu",
            RegistrationStatus.WAITLISTED, NOW.minusHours(1));
        ReflectionTestUtils.setField(waiting, "id", 101L);
        when(registrationRepository.findEventIdByRegistrationId(101L)).thenReturn(Optional.of(11L));
        when(registrationRepository.findByIdForUpdate(101L)).thenReturn(Optional.of(waiting));
        when(eventRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(event));
        when(registrationRepository.save(any(Registration.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        CancellationResponse response = registrationService.cancel(101L);

        assertEquals(RegistrationStatus.CANCELLED, waiting.getStatus());
        assertTrue(response.message().contains("cancelled"));
        verify(registrationRepository, never()).findFirstByEvent_IdAndStatusOrderByRegisteredAtAscIdAsc(
            any(), any()
        );
    }

    @Test
    void rejectsCancellationWhenRegistrationDoesNotExist() {
        when(registrationRepository.findEventIdByRegistrationId(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> registrationService.cancel(999L));
        verify(eventRepository, never()).findByIdForUpdate(any());
        verify(registrationRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void rejectsCancellationWhenRegistrationIsAlreadyCancelled() {
        CampusEvent event = openEvent(12L, 1);
        Registration cancelled = new Registration(event, "Old Attendee", "old@example.edu",
            RegistrationStatus.CANCELLED, NOW.minusDays(2));
        ReflectionTestUtils.setField(cancelled, "id", 102L);
        when(registrationRepository.findEventIdByRegistrationId(102L)).thenReturn(Optional.of(12L));
        when(registrationRepository.findByIdForUpdate(102L)).thenReturn(Optional.of(cancelled));
        when(eventRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(event));

        assertThrows(ConflictException.class, () -> registrationService.cancel(102L));
        verify(registrationRepository, never()).save(any(Registration.class));
    }

    private CampusEvent openEvent(long id, int capacity) {
        CampusEvent event = new CampusEvent("Test Event", "Testing fixture", NOW.plusDays(3), capacity, NOW);
        ReflectionTestUtils.setField(event, "id", id);
        return event;
    }
                                                  }
