package edu.seatwise.dto.response;

public record CancellationResponse(
    Long cancelledRegistrationId,
    Long promotedRegistrationId,
    String message
) {
}
