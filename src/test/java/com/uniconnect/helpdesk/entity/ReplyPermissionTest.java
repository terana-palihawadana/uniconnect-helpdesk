package com.uniconnect.helpdesk.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ReplyPermissionTest {

    private User student;
    private User assignedStaff;
    private User otherStaff;
    private User admin;
    private Ticket ticket;

    private static User user(long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername(role.toLowerCase() + id);
        u.setRole(role);
        return u;
    }

    @BeforeEach
    void setUp() {
        student = user(1, "STUDENT");
        assignedStaff = user(2, "ACADEMIC");
        otherStaff = user(3, "ACADEMIC");
        admin = user(4, "ADMIN");

        ticket = new Ticket();
        ticket.setAssignedTo(assignedStaff);
    }

    private Reply replyBy(User author, int minutesAgo) {
        Reply reply = new Reply();
        reply.setUser(author);
        reply.setTicket(ticket);
        reply.setCreatedAt(LocalDateTime.now().minusMinutes(minutesAgo));
        return reply;
    }

    @Test
    void assignedStaffCanEditWithin15Minutes() {
        assertTrue(replyBy(assignedStaff, 5).canEdit(assignedStaff));
        assertFalse(replyBy(assignedStaff, 20).canEdit(assignedStaff));
    }

    @Test
    void unrelatedStaffCannotEdit() {
        assertFalse(replyBy(assignedStaff, 1).canEdit(otherStaff));
    }

    @Test
    void nobodyCanRewriteSomeoneElsesWords() {
        assertFalse(replyBy(student, 1).canEdit(assignedStaff));
        assertFalse(replyBy(student, 1).canEdit(admin));
        assertFalse(replyBy(student, 1).canDelete(assignedStaff));
    }

    @Test
    void adminCanRemoveARecentReply() {
        assertTrue(replyBy(student, 30).canDelete(admin));
        assertFalse(replyBy(student, 90).canDelete(admin));
    }

    @Test
    void aReplyIsLockedOnceTheOtherPersonHasReadIt() {
        Reply reply = replyBy(assignedStaff, 1);
        reply.setViewed(true);
        assertFalse(reply.canEdit(assignedStaff));
        assertFalse(reply.canDelete(assignedStaff));
    }

    @Test
    void assignedStaffCanDeleteWithinOneHour() {
        assertTrue(replyBy(assignedStaff, 30).canDelete(assignedStaff));
        assertFalse(replyBy(assignedStaff, 90).canDelete(assignedStaff));
    }

    @Test
    void studentCannotDeleteEvenOwnReply() {
        assertFalse(replyBy(student, 1).canDelete(student));
    }

    @Test
    void nobodyHasPermissionWithoutUser() {
        assertFalse(replyBy(assignedStaff, 1).canEdit(null));
        assertFalse(replyBy(assignedStaff, 1).canDelete(null));
    }
}
