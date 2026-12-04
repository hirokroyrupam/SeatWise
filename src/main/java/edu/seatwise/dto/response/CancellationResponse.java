package edu.seatwise.dto.response;

public record CancellationResponse(
    Long registrationId,
    Long promotedRegistrationId,
    String message
) {}
