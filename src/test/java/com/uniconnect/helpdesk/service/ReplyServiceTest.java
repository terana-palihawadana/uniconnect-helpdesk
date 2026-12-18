package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.ReplyRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReplyServiceTest {

    @Mock private ReplyRepository replyRepository;
    @Mock private SystemNoteService systemNoteService;
    @Mock private TicketHistoryService ticketHistoryService;
    @Mock private TicketRepository ticketRepository;
    @InjectMocks private ReplyService replyService;

    private final User student = user(1, "STUDENT");
    private final User staff = user(2, "SUPPORT");
    private Ticket ticket;

    private static User user(long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername(role.toLowerCase());
        u.setRole(role);
        return u;
    }

    @BeforeEach
    void setUp() {
        ticket = new Ticket();
        ticket.setTitle("Wifi");
        ticket.setSubmittedBy(student);
        ticket.setAssignedTo(staff);
        ticket.setStatus(Ticket.TicketStatus.RESOLVED);
    }

    @Test
    void studentReplyReopensAResolvedTicket() throws Exception {
        replyService.createReply("It stopped again", null, ticket, student, null);

        assertEquals(Ticket.TicketStatus.IN_PROGRESS, ticket.getStatus());
        verify(ticketRepository).save(ticket);
        verify(systemNoteService).createSystemNote(eq(ticket), isNull(), contains("reopened"), eq(student),
                eq(SystemNote.NoteType.TICKET_STATUS));
    }

    @Test
    void nobodyCanReplyToAClosedTicket() {
        ticket.setStatus(Ticket.TicketStatus.CLOSED);
        for (User author : new User[]{student, staff}) {
            assertThrows(IllegalStateException.class,
                    () -> replyService.createReply("Still broken", null, ticket, author, null));
        }
        verifyNoInteractions(replyRepository, ticketRepository);
    }

    @Test
    void reopeningClearsTheResolvedTime() {
        ticket.setResolvedAt(java.time.LocalDateTime.now());
        replyService.createReply("It stopped again", null, ticket, student, null);
        assertEquals(null, ticket.getResolvedAt());
    }

    @Test
    void blankOrTooLongRepliesAreNotSaved() {
        for (String content : new String[]{"  \r\n", "x".repeat(2001)}) {
            assertThrows(IllegalArgumentException.class,
                    () -> replyService.createReply(content, null, ticket, student, null));
        }
        verifyNoInteractions(replyRepository);
    }

    @Test
    void theDefaultSubjectFitsEvenForTheLongestTitle() {
        ticket.setTitle("x".repeat(255));
        replyService.createReply("Hello", null, ticket, staff, null);
        verify(replyRepository).save(argThat(reply -> reply.getSubject().length() == 255));
    }

    @Test
    void staffReplyLeavesAResolvedTicketResolved() throws Exception {
        replyService.createReply("Glad it helped", null, ticket, staff, null);

        assertEquals(Ticket.TicketStatus.RESOLVED, ticket.getStatus());
        verifyNoInteractions(ticketRepository);
    }
}
