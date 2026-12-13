package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "session_bookings")
@Data
public class SessionBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // If the student is deleted → delete their sessions
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_session_student"))
    private User student;

    // If the academic is deleted → keep the session, set academic = NULL
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_id", foreignKey = @ForeignKey(name = "fk_session_academic"))
    private User academic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime requestedAt = LocalDateTime.now();

    private LocalDateTime assignedStartTime;

    @Column(length = 1000)
    private String note;

    private LocalDateTime updatedAt;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum BookingStatus {
        PENDING,
        ACCEPTED,
        REJECTED,
        CANCELLED
    }

    public String getAcademicName() {
        return academic == null ? User.FORMER_STAFF : academic.getUsername();
    }

    public boolean canEditOrDelete(User user) {
        return this.status == BookingStatus.PENDING &&
                this.student != null &&
                this.student.getId().equals(user.getId());
    }

    public boolean canAcceptOrReject(User user) {
        return this.status == BookingStatus.PENDING &&
                this.academic != null &&
                this.academic.getId().equals(user.getId());
    }
}
