package edu.seatwise.dto.response;

import edu.seatwise.domain.EventStatus;

import java.time.LocalDateTime;

public record EventResponse(
    Long id,
    String title,
    String description,
    LocalDateTime startsAt,
    int capacity,
    long confirmedCount,
    long waitlistCount,
    int seatsRemaining,
    EventStatus status
) {
}
