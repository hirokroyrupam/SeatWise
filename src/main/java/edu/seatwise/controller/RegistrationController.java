package edu.seatwise.controller;

import edu.seatwise.dto.request.RegisterAttendeeRequest;
import edu.seatwise.dto.response.CancellationResponse;
import edu.seatwise.dto.response.RegistrationResponse;
import edu.seatwise.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RegistrationController {
    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/events/{eventId}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@PathVariable Long eventId,
                                         @Valid @RequestBody RegisterAttendeeRequest request) {
        return registrationService.register(eventId, request);
    }

    @GetMapping("/events/{eventId}/registrations")
    public List<RegistrationResponse> getForEvent(@PathVariable Long eventId) {
        return registrationService.getForEvent(eventId);
    }

    @DeleteMapping("/registrations/{registrationId}")
    public CancellationResponse cancel(@PathVariable Long registrationId) {
        return registrationService.cancel(registrationId);
    }
}
