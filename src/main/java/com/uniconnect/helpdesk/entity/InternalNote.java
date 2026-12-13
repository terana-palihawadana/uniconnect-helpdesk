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

    // Always belongs to a ticket
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false, foreignKey = @ForeignKey(name = "fk_internal_ticket"))
    private Ticket ticket;

    // Belongs to a user — keep the note when the user is deleted, set user = NULL
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_internal_user"))
    private User user;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private boolean edited = false;

    // Lifecycle Hooks
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public String getAuthorName() {
        return user == null ? User.FORMER_STAFF : user.getUsername();
    }

    // Permission Helpers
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
