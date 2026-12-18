package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tickets")
@Data
public class Ticket {

    // Conversation pages mix tickets, replies and system notes in one list; templates cannot check classes
    public String getTimelineType() { return "ticket"; }

    // The number people see and quote, such as UC-2026-0042
    public static String readableId(int year, long id) {
        return String.format("UC-%d-%04d", year, id);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String ticketId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketPriority priority = TicketPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private String attachmentPath;

    // When it was last marked as resolved; it closes CLOSE_AFTER_DAYS later unless the student replies
    private LocalDateTime resolvedAt;

    public static final int CLOSE_AFTER_DAYS = 7;

    // -----------------------------
    // Relationships
    // -----------------------------

    // Submitter (student or staff) — keep ticket even if user deleted
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_ticket_submitted_by"))
    private User submittedBy;

    // Assigned staff — keep ticket if staff deleted
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id", foreignKey = @ForeignKey(name = "fk_ticket_assigned_to"))
    private User assignedTo;

    // Replies
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt ASC")
    private List<Reply> replies = new ArrayList<>();

    // History
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt ASC")
    private List<TicketHistory> history = new ArrayList<>();

    // System Notes
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SystemNote> systemNotes = new ArrayList<>();

    // Transient (not persisted)
    @Transient
    private List<PersonalNote> personalNotes = new ArrayList<>();

    @Transient
    private Feedback feedback;

    // Lifecycle Hooks
    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // Resolved or closed: the work on it is done
    public boolean isFinished() {
        return status == TicketStatus.RESOLVED || status == TicketStatus.CLOSED;
    }

    public boolean isClosed() {
        return status == TicketStatus.CLOSED;
    }

    // The student can change the ticket until staff pick it up; after that they add details in the conversation
    public boolean isEditable() {
        return status == TicketStatus.OPEN && assignedTo == null;
    }

    public static final String NOT_EDITABLE =
            "Staff are already working on this ticket, so it can no longer be edited. Add any details in the conversation.";

    // Permission Helpers

    // Conversation, history and attachments: the submitter, the staff who handle this type of ticket and admins
    public boolean canView(User currentUser) {
        if (currentUser == null) return false;
        return isSubmittedBy(currentUser) || isAssignedTo(currentUser) || isHandledBy(currentUser)
                || currentUser.hasRole("ADMIN");
    }

    // A conversation is between the submitter and the assigned staff member; everyone else only reads
    public boolean canReply(User currentUser) {
        return currentUser != null && (isSubmittedBy(currentUser) || isAssignedTo(currentUser));
    }

    // Support staff take IT and administration tickets, academic staff take academic ones
    public boolean isHandledBy(User staff) {
        return staff != null && category != null && staff.hasRole(category.getStaffRole());
    }

    public boolean isAssignedTo(User currentUser) {
        return currentUser != null && assignedTo != null && assignedTo.getId().equals(currentUser.getId());
    }

    public boolean isSubmittedBy(User currentUser) {
        return submittedBy != null && submittedBy.getId().equals(currentUser.getId());
    }

    // Enums (the label is shown on pages, the name is stored in the database)
    public enum TicketCategory {
        ACADEMIC("Academic", "ACADEMIC"),
        IT_SERVICES("IT Services", "SUPPORT"),
        ADMINISTRATION("Administration", "SUPPORT");

        private final String label;
        private final String staffRole; // role that answers this type of ticket
        TicketCategory(String label, String staffRole) { this.label = label; this.staffRole = staffRole; }
        public String getLabel() { return label; }
        public String getStaffRole() { return staffRole; }

        // The types of ticket a staff member's team answers
        public static java.util.List<TicketCategory> handledBy(User staff) {
            return java.util.Arrays.stream(values()).filter(c -> staff != null && staff.hasRole(c.staffRole)).toList();
        }
    }

    public enum TicketPriority {
        LOW("Low"), MEDIUM("Medium"), HIGH("High");

        private final String label;
        TicketPriority(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum TicketStatus {
        OPEN("Open"), IN_PROGRESS("In progress"), RESOLVED("Resolved"), CLOSED("Closed");

        private final String label;
        TicketStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }
}
