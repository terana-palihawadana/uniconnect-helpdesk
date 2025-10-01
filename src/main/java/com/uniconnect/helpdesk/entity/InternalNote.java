package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "internal_notes")
@Data
public class InternalNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2000)
    private String content;

    //  Always belongs to a ticket
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    //  Belongs to a staff user
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private boolean edited = false;

    // Automatically set timestamps and flags during entity lifecycle
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        this.edited = true;
    }

    //  Helpers
    public boolean canEdit(User currentUser) {
        if (currentUser == null) return false;
        return this.user != null &&
                (this.user.getId().equals(currentUser.getId()) ||
                        currentUser.hasRole("ADMIN"));
    }

    public boolean canDelete(User currentUser) {
        if (currentUser == null) return false;
        return this.user != null &&
                (this.user.getId().equals(currentUser.getId()) ||
                        currentUser.hasRole("ADMIN"));
    }
}
