package edu.seatwise.service;

import edu.seatwise.domain.RegistrationStatus;
import edu.seatwise.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;

class RegistrationRulesTest {
    private final RegistrationRules rules = new RegistrationRules();

    @ParameterizedTest
    @ValueSource(strings = {"ALICE@EXAMPLE.EDU", "Alice@Example.edu", "  alice@example.edu  "})
    void normalizesEmailWithoutCaseOrWhitespaceDifferences(String email) {
        assertEquals("alice@example.edu", rules.normalizeEmail(email));
    }

    @Test
    void normalizesAValidEmailWithoutThrowing() {
        String normalized = assertDoesNotThrow(() -> rules.normalizeEmail("  ALICE@EXAMPLE.EDU  "));
        assertEquals("alice@example.edu", normalized);
        assertNotEquals("ALICE@EXAMPLE.EDU", normalized);
    }

    @ParameterizedTest
    @CsvSource({
        "true, false, 0, 2, CONFIRMED",
        "true, false, 1, 2, CONFIRMED",
        "true, false, 2, 2, WAITLISTED",
        "true, false, 3, 2, WAITLISTED"
    })
    void choosesConfirmedOrWaitlistedAtSeatBoundary(boolean eventOpen, boolean duplicate,
                                                     long confirmed, int capacity,
                                                     RegistrationStatus expected) {
        assertEquals(expected, rules.determineStatus(eventOpen, duplicate, confirmed, capacity));
    }

    @ParameterizedTest
    @CsvFileSource(resources = "/testdata/registration-decision-cases.csv", numLinesToSkip = 1)
    void appliesDecisionTableCasesFromCsv(boolean eventOpen, boolean duplicate,
                                          long confirmed, int capacity, String expected) {
        assertEquals(RegistrationStatus.valueOf(expected),
            rules.determineStatus(eventOpen, duplicate, confirmed, capacity));
    }

    @ParameterizedTest
    @MethodSource("rejectedDecisionCases")
    void rejectsClosedEventsAndDuplicateRegistrations(boolean eventOpen, boolean duplicate,
                                                       long confirmed, int capacity,
                                                       String expectedMessage) {
        ConflictException exception = assertThrows(ConflictException.class,
            () -> rules.determineStatus(eventOpen, duplicate, confirmed, capacity));
        assertEquals(expectedMessage, exception.getMessage());
    }

    static Stream<Arguments> rejectedDecisionCases() {
        return Stream.of(
            Arguments.of(false, false, 0L, 5, "Registration is closed for this event"),
            Arguments.of(true, true, 0L, 5, "This email is already registered for this event")
        );
    }

    @Test
    void decisionCompletesWithinReasonableUnitTestTime() {
        assertTimeout(Duration.ofSeconds(2), () ->
            assertEquals(RegistrationStatus.CONFIRMED,
                rules.determineStatus(true, false, 0, 1))
        );
    }
}
