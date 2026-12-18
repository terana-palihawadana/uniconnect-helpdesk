package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
@Data
public class User {

    // Shown in place of the name once a staff member's account is deleted
    public static final String FORMER_STAFF = "Former staff member";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role; // ADMIN, ACADEMIC, SUPPORT, STUDENT

    @Column(unique = true, nullable = false)
    private String email;

    // Relationships (cascade + orphan handling)

    // Tickets submitted by this user → delete when user deleted
    @OneToMany(mappedBy = "submittedBy", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Ticket> submittedTickets = new ArrayList<>();

    // Tickets assigned to this user → nullify on delete
    @OneToMany(mappedBy = "assignedTo")
    private List<Ticket> assignedTickets = new ArrayList<>();

    // Replies created by this user → keep, set NULL (a student's replies go with their tickets)
    @OneToMany(mappedBy = "user")
    private List<Reply> replies = new ArrayList<>();

    // Internal notes created by this user → keep for the next staff member, set NULL
    @OneToMany(mappedBy = "user")
    private List<InternalNote> internalNotes = new ArrayList<>();

    // Personal notes created by this user → delete when user deleted
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PersonalNote> personalNotes = new ArrayList<>();

    // Session bookings where this user is the student → delete when student deleted
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SessionBooking> studentSessions = new ArrayList<>();

    // Session bookings where this user is the academic → keep sessions, nullify academic
    @OneToMany(mappedBy = "academic")
    private List<SessionBooking> academicSessions = new ArrayList<>();

    // System notes triggered by this user → keep, set NULL
    @OneToMany(mappedBy = "triggeredBy")
    private List<SystemNote> systemNotes = new ArrayList<>();

    // Ticket history entries by this user → keep, set NULL
    @OneToMany(mappedBy = "user")
    private List<TicketHistory> historyEntries = new ArrayList<>();

    // Helper Methods
    public boolean hasRole(String roleName) {
        if (role == null || roleName == null) return false;
        String normalizedRole = role.trim().toUpperCase();
        String normalizedInput = roleName.trim().toUpperCase();

        if (!normalizedRole.startsWith("ROLE_")) normalizedRole = "ROLE_" + normalizedRole;
        if (!normalizedInput.startsWith("ROLE_")) normalizedInput = "ROLE_" + normalizedInput;

        return normalizedRole.equals(normalizedInput);
    }

    // Staff who answer tickets: support staff and academic staff
    public boolean isStaff() {
        return hasRole("SUPPORT") || hasRole("ACADEMIC");
    }

    public String getRoleLabel() {
        if (hasRole("SUPPORT")) return "Support staff";
        if (hasRole("ACADEMIC")) return "Academic staff";
        if (hasRole("ADMIN")) return "Admin";
        return "Student";
    }

    // Cleanup Hook: Before Deleting User
    @PreRemove
    private void preRemove() {
        // Nullify ticket assignments to avoid FK constraint errors
        if (assignedTickets != null) {
            for (Ticket t : assignedTickets) {
                t.setAssignedTo(null);
            }
        }

        // Keep their session bookings, without the academic
        if (academicSessions != null) {
            for (SessionBooking s : academicSessions) {
                s.setAcademic(null);
                // Nobody is left to answer these
                if (s.getStatus() == SessionBooking.BookingStatus.PENDING) {
                    s.setStatus(SessionBooking.BookingStatus.CANCELLED);
                }
            }
        }

        // Keep the conversations and notes complete for everyone else
        if (replies != null) {
            for (Reply r : replies) {
                r.setUser(null);
            }
        }
        if (internalNotes != null) {
            for (InternalNote n : internalNotes) {
                n.setUser(null);
            }
        }
        if (systemNotes != null) {
            for (SystemNote n : systemNotes) {
                n.setTriggeredBy(null);
            }
        }
        if (historyEntries != null) {
            for (TicketHistory h : historyEntries) {
                h.setUser(null);
                h.setPerformedBy(FORMER_STAFF);
            }
        }
    }
}
