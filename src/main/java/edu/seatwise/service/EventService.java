package edu.seatwise.service;

import edu.seatwise.domain.CampusEvent;
import edu.seatwise.domain.EventStatus;
import edu.seatwise.domain.RegistrationStatus;
import edu.seatwise.dto.request.CreateEventRequest;
import edu.seatwise.dto.response.EventResponse;
import edu.seatwise.exception.BadRequestException;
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
public class EventService {
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final Clock clock;

    public EventService(EventRepository eventRepository,
                        RegistrationRepository registrationRepository,
                        Clock clock) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.clock = clock;
    }

    @Transactional
    public EventResponse create(CreateEventRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (!request.startsAt().isAfter(now)) {
            throw new BadRequestException("Event start time must be in the future");
        }
        CampusEvent event = new CampusEvent(
            request.title().trim(), request.description() == null ? "" : request.description().trim(),
            request.startsAt(), request.capacity(), now
        );
        return toResponse(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public EventResponse getById(Long eventId) {
        CampusEvent event = eventRepository.findById(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found"));
        return toResponse(event);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAll(EventStatus status) {
        List<CampusEvent> events = status == null
            ? eventRepository.findAllByOrderByStartsAtAsc()
            : eventRepository.findByStatusOrderByStartsAtAsc(status);
        return events.stream().map(this::toResponse).toList();
    }

    @Transactional
    public EventResponse cancel(Long eventId) {
        CampusEvent event = eventRepository.findByIdForUpdate(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found"));
        if (event.getStatus() != EventStatus.OPEN) {
            throw new ConflictException("Only an open event can be cancelled");
        }
        event.cancelEvent();
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public EventResponse close(Long eventId) {
        CampusEvent event = eventRepository.findByIdForUpdate(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found"));
        if (event.getStatus() != EventStatus.OPEN) {
            throw new ConflictException("Only an open event can be closed");
        }
        event.close();
        return toResponse(eventRepository.save(event));
    }

    private EventResponse toResponse(CampusEvent event) {
        long confirmed = registrationRepository.countByEvent_IdAndStatus(
            event.getId(), RegistrationStatus.CONFIRMED
        );
        long waitlisted = registrationRepository.countByEvent_IdAndStatus(
            event.getId(), RegistrationStatus.WAITLISTED
        );
        int seatsRemaining = (int) Math.max(0, event.getCapacity() - confirmed);
        return new EventResponse(
            event.getId(), event.getTitle(), event.getDescription(), event.getStartsAt(),
            event.getCapacity(), confirmed, waitlisted, seatsRemaining, event.getStatus()
        );
    }
}
