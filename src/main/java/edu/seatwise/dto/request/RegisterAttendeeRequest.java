package edu.seatwise.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterAttendeeRequest(
    @NotBlank(message = "Attendee name is required")
    @Size(min = 2, max = 60, message = "Attendee name must contain between 2 and 60 characters")
    String attendeeName,

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Email(message = "Email format is invalid")
    @Size(max = 254, message = "Email cannot exceed 254 characters")
    String email
) {
    public RegisterAttendeeRequest {
        if (attendeeName != null) attendeeName = attendeeName.trim();
        if (email != null) email = email.trim();
        if (attendeeName != null) {
            attendeeName = attendeeName.trim();
        }
        if (email != null) {
            email = email.trim();
        }
    }
}
