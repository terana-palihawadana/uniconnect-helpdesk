package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_history")
@Data
public class TicketHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "ticket_id", nullable = true)
    private Ticket ticket;

    @Column(nullable = false)
    private String action;   // e.g. "Ticket Created", "Assigned", "Reply Added"

    // Who did it; empty when the system did it or their account was deleted
    @ManyToOne
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_history_user"))
    private User user;

    // The name at the time, kept as text: "System", a username, or User.FORMER_STAFF after deletion
    @Column(nullable = false)
    private String performedBy;

    @Column(length = 1000)
    private String details;  // Extra details

    // Use actual column in DB
    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public boolean isAutomatic() {
        return user == null && SYSTEM.equalsIgnoreCase(performedBy);
    }

    // The current name of the account, so a renamed user shows their new name
    public String getPerformerName() {
        if (user != null) return user.getUsername();
        return isAutomatic() ? "System" : User.FORMER_STAFF;
    }

    public static final String SYSTEM = "System";

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
