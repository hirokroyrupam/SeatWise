package edu.seatwise.dto.response;

import edu.seatwise.domain.RegistrationStatus;

import java.time.LocalDateTime;

public record RegistrationResponse(
    Long id,
    Long eventId,
    String attendeeName,
    String normalizedEmail,
    RegistrationStatus status,
    LocalDateTime registeredAt
) {}
    String email,
    RegistrationStatus status,
    LocalDateTime registeredAt
) {
}
