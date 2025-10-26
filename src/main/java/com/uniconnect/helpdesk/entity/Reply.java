package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "replies")
@Data
public class Reply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String subject;

    @Column(nullable = false, length = 2000)
    private String content;

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reply_ticket"))
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_reply_user"))
    private User user;

    @OneToMany(mappedBy = "reply", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Attachment> attachments = new ArrayList<>();

    // Metadata
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private boolean edited = false;

    @Column(nullable = false)
    private boolean viewed = false;

    // Lifecycle Hooks
    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.subject == null || this.subject.isBlank()) {
            this.subject = (ticket != null && ticket.getTitle() != null)
                    ? "Re: " + ticket.getTitle()
                    : "Re: (no title)";
        }
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        this.edited = true;
    }

    // Permission Helpers
    public boolean canEdit(User currentUser) {
        if (currentUser == null || user == null || ticket == null) return false;

        boolean isReplyOwner = user.getId().equals(currentUser.getId());
        boolean isAssignedStaff = ticket.getAssignedTo() != null &&
                ticket.getAssignedTo().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.hasRole("ADMIN");
        boolean within15Mins = createdAt.plusMinutes(15).isAfter(LocalDateTime.now());

        return (isReplyOwner && within15Mins) || (isAssignedStaff && within15Mins) || isAdmin;
    }

    public boolean canDelete(User currentUser) {
        if (currentUser == null || user == null || ticket == null) return false;

        boolean isAssignedStaff = ticket.getAssignedTo() != null &&
                ticket.getAssignedTo().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.hasRole("ADMIN");
        boolean withinOneHour = createdAt.plusHours(1).isAfter(LocalDateTime.now());

        return (isAssignedStaff || isAdmin) && withinOneHour;
    }
}
