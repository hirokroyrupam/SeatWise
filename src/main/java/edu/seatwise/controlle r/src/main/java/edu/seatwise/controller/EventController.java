package edu.seatwise.controller;

import edu.seatwise.domain.EventStatus;
import edu.seatwise.dto.request.CreateEventRequest;
import edu.seatwise.dto.response.EventResponse;
import edu.seatwise.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.create(request);
    }

    @GetMapping
    public List<EventResponse> getAll(@RequestParam(required = false) EventStatus status) {
        return eventService.getAll(status);
    }

    @GetMapping("/{eventId}")
    public EventResponse getById(@PathVariable Long eventId) {
        return eventService.getById(eventId);
    }

    @PatchMapping("/{eventId}/close")
    public EventResponse close(@PathVariable Long eventId) {
        return eventService.close(eventId);
    }

    @PatchMapping("/{eventId}/cancel")
    public EventResponse cancel(@PathVariable Long eventId) {
        return eventService.cancel(eventId);
    }
}
