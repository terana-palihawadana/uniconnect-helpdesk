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

    // Conversation pages mix tickets, replies and system notes in one list; templates cannot check classes
    public String getTimelineType() { return "reply"; }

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

    // The author is empty once a staff member's account is deleted
    public String getAuthorName() {
        return user == null ? User.FORMER_STAFF : user.getUsername();
    }

    public boolean isFromStudent() {
        return user != null && ticket.isSubmittedBy(user);
    }

    // Permission Helpers
    // People can only change their own words, and only until the other person has read them
    public boolean canEdit(User currentUser) {
        return isAuthor(currentUser) && !viewed && createdAt.plusMinutes(15).isAfter(LocalDateTime.now());
    }

    // The assigned staff member can take back an unread reply; admins can remove any recent reply
    public boolean canDelete(User currentUser) {
        if (currentUser == null || ticket == null) return false;

        boolean ownUnreadReply = isAuthor(currentUser) && ticket.isAssignedTo(currentUser) && !viewed;
        boolean withinOneHour = createdAt.plusHours(1).isAfter(LocalDateTime.now());

        return (ownUnreadReply || currentUser.hasRole("ADMIN")) && withinOneHour;
    }

    private boolean isAuthor(User currentUser) {
        return currentUser != null && user != null && user.getId().equals(currentUser.getId());
    }
}
