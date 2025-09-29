package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_notes")
@Data
public class SystemNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ✅ Always belongs to a ticket
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    // ✅ Optional: belongs to a specific reply (for edit/delete logs)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reply_id")
    private Reply reply;

    // ✅ Who triggered the system note (staff/admin)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "triggered_by")
    private User triggeredBy;

    @Column(nullable = false, length = 1000)
    private String content;  // e.g. "Reply #123 deleted by John"

    // ✅ Classify system note type
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private NoteType type;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum NoteType {
        REPLY_EDITED,
        REPLY_DELETED,
        TICKET_STATUS,
        OTHER
    }
}
