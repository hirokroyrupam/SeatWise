package edu.seatwise.service;

import edu.seatwise.domain.RegistrationStatus;
import edu.seatwise.exception.ConflictException;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class RegistrationRules {
    public RegistrationStatus determineStatus(boolean eventOpen, boolean duplicate,
                                              long confirmedCount, int capacity) {
        if (!eventOpen) {
            throw new ConflictException("Registration is closed for this event");
        }
        if (duplicate) {
            throw new ConflictException("This email is already registered for this event");
        }
        if (confirmedCount < capacity) {
            return RegistrationStatus.CONFIRMED;
        }
        return RegistrationStatus.WAITLISTED;
    }

    public String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be blank");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
