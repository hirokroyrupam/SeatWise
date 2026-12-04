package edu.seatwise.repository;

import edu.seatwise.domain.CampusEvent;
import edu.seatwise.domain.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<CampusEvent, Long> {
    List<CampusEvent> findAllByOrderByStartsAtAsc();

    List<CampusEvent> findByStatusOrderByStartsAtAsc(EventStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from CampusEvent event where event.id = :eventId")
    Optional<CampusEvent> findByIdForUpdate(@Param("eventId") Long eventId);
}
