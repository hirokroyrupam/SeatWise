package edu.seatwise.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "event_registrations",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_event_normalized_email",
        columnNames = {"event_id", "normalized_email"}
    )
)
public class Registration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private CampusEvent event;

    @Column(name = "attendee_name", nullable = false, length = 60)
    private String attendeeName;

    @Column(name = "normalized_email", nullable = false, length = 254)
    private String normalizedEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    protected Registration() {
    }

    public Registration(CampusEvent event, String attendeeName, String normalizedEmail,
                        RegistrationStatus status, LocalDateTime registeredAt) {
        this.event = event;
        this.attendeeName = attendeeName;
        this.normalizedEmail = normalizedEmail;
        this.status = status;
        this.registeredAt = registeredAt;
    }

    public void cancel(LocalDateTime cancelledAt) {
        this.status = RegistrationStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
    }

    public void promote() {
        if (status != RegistrationStatus.WAITLISTED) {
            throw new IllegalStateException("Only a waitlisted registration can be promoted");
        }
        this.status = RegistrationStatus.CONFIRMED;
    }

    public Long getId() {
        return id;
    }

    public CampusEvent getEvent() {
        return event;
    }

    public String getAttendeeName() {
        return attendeeName;
    }

    public String getNormalizedEmail() {
        return normalizedEmail;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }
}
