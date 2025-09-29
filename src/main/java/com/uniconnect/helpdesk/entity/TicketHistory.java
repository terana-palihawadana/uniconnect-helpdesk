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
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Column(nullable = false)
    private String action;   // e.g. "Ticket Created", "Assigned", "Reply Added"

    @Column(nullable = false)
    private String performedBy; // Username of who did it

    @Column(length = 1000)
    private String details;  // Extra details

    // ✅ Use actual column in DB
    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
