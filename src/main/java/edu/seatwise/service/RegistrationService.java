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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RegistrationService {
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationRules registrationRules;
    private final Clock clock;

    public RegistrationService(EventRepository eventRepository,
                               RegistrationRepository registrationRepository,
                               RegistrationRules registrationRules,
                               Clock clock) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.registrationRules = registrationRules;
        this.clock = clock;
    }

    @Transactional
    public RegistrationResponse register(Long eventId, RegisterAttendeeRequest request) {
        CampusEvent event = eventRepository.findByIdForUpdate(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found"));

        String normalizedEmail = registrationRules.normalizeEmail(request.email());
        boolean duplicate = registrationRepository.existsByEvent_IdAndNormalizedEmail(
            eventId, normalizedEmail
        );
        long confirmedCount = registrationRepository.countByEvent_IdAndStatus(
            eventId, RegistrationStatus.CONFIRMED
        );
        boolean eventOpen = event.isRegistrationOpenAt(LocalDateTime.now(clock));

        RegistrationStatus status = registrationRules.determineStatus(
            eventOpen, duplicate, confirmedCount, event.getCapacity()
        );
        Registration registration = new Registration(
            event, request.attendeeName().trim(), normalizedEmail, status, LocalDateTime.now(clock)
        );
        return toResponse(registrationRepository.save(registration));
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getForEvent(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event " + eventId + " was not found");
        }
        return registrationRepository.findByEvent_IdOrderByRegisteredAtAscIdAsc(eventId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    public CancellationResponse cancel(Long registrationId) {
        // Lock order is always event first, then registration, to serialize operations for one event.
        Long eventId = registrationRepository.findEventIdByRegistrationId(registrationId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Registration " + registrationId + " was not found"
            ));
        CampusEvent event = eventRepository.findByIdForUpdate(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found"));
        Registration registration = registrationRepository.findByIdForUpdate(registrationId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Registration " + registrationId + " was not found"
            ));

        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new ConflictException("This registration has already been cancelled");
        }

        boolean wasConfirmed = registration.getStatus() == RegistrationStatus.CONFIRMED;
        registration.cancel(LocalDateTime.now(clock));
        Registration promoted = null;

        if (wasConfirmed && event.isRegistrationOpenAt(LocalDateTime.now(clock))) {
            promoted = registrationRepository.findFirstByEvent_IdAndStatusOrderByRegisteredAtAscIdAsc(
                eventId, RegistrationStatus.WAITLISTED
            ).orElse(null);
            if (promoted != null) {
                promoted.promote();
                registrationRepository.save(promoted);
            }
        }

        registrationRepository.save(registration);
        String message = promoted == null
            ? "Registration cancelled"
            : "Registration cancelled and the earliest waitlisted attendee was promoted";
        return new CancellationResponse(registration.getId(),
            promoted == null ? null : promoted.getId(), message);
    }

    private RegistrationResponse toResponse(Registration registration) {
        return new RegistrationResponse(
            registration.getId(), registration.getEvent().getId(), registration.getAttendeeName(),
            registration.getNormalizedEmail(), registration.getStatus(), registration.getRegisteredAt()
        );
    }
}
