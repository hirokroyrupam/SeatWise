package edu.seatwise.repository;

import edu.seatwise.domain.Registration;
import edu.seatwise.domain.RegistrationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    @Query("select registration.event.id from Registration registration where registration.id = :registrationId")
    Optional<Long> findEventIdByRegistrationId(@Param("registrationId") Long registrationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select registration from Registration registration where registration.id = :registrationId")
    Optional<Registration> findByIdForUpdate(@Param("registrationId") Long registrationId);

    boolean existsByEvent_IdAndNormalizedEmail(Long eventId, String normalizedEmail);

    long countByEvent_IdAndStatus(Long eventId, RegistrationStatus status);

    List<Registration> findByEvent_IdOrderByRegisteredAtAscIdAsc(Long eventId);

    Optional<Registration> findFirstByEvent_IdAndStatusOrderByRegisteredAtAscIdAsc(
        Long eventId, RegistrationStatus status
    );
}
