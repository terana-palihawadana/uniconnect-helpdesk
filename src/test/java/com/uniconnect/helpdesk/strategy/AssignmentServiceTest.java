package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.SystemNoteService;
import com.uniconnect.helpdesk.service.TicketHistoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private UserRepository userRepository;
    @Mock private AssignmentContext assignmentContext;
    @Mock private RoundRobinAssignment roundRobinAssignment;
    @Mock private ManualAssignment manualAssignment;
    @Mock private TicketHistoryService ticketHistoryService;
    @Mock private SystemNoteService systemNoteService;
    @InjectMocks private AssignmentService assignmentService;

    private static User staff(long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername(role.toLowerCase() + id);
        u.setRole(role);
        return u;
    }

    private static Ticket ticket(Ticket.TicketCategory category) {
        Ticket ticket = new Ticket();
        ticket.setCategory(category);
        ticket.setStatus(Ticket.TicketStatus.OPEN);
        ticket.setCreatedAt(LocalDateTime.now().minusHours(30));
        return ticket;
    }

    @Test
    void staffCanOnlyClaimTicketsTheirTeamHandles() {
        Ticket ticket = ticket(Ticket.TicketCategory.IT_SERVICES);

        assertThrows(IllegalStateException.class,
                () -> assignmentService.assignTicket(ticket, staff(1, "ACADEMIC"), true));
        verifyNoInteractions(manualAssignment);

        User support = staff(2, "SUPPORT");
        assignmentService.assignTicket(ticket, support, true);
        verify(manualAssignment).assignByUser(support, ticket);
        verify(systemNoteService).createSystemNote(eq(ticket), isNull(), anyString(), eq(support),
                eq(SystemNote.NoteType.TICKET_STATUS));
    }

    @Test
    void aClaimedTicketCannotBeTakenFromAColleague() {
        Ticket ticket = ticket(Ticket.TicketCategory.ACADEMIC);
        ticket.setAssignedTo(staff(1, "ACADEMIC"));

        assertThrows(IllegalStateException.class,
                () -> assignmentService.assignTicket(ticket, staff(2, "ACADEMIC"), true));
    }

    @Test
    void automaticAssignmentPicksFromTheRightTeam() {
        User support = staff(7, "SUPPORT");
        Ticket ticket = ticket(Ticket.TicketCategory.ADMINISTRATION);
        when(ticketRepository.findByStatusAndAssignedToIsNullAndCreatedAtBefore(eq(Ticket.TicketStatus.OPEN), any()))
                .thenReturn(List.of(ticket));
        when(userRepository.findByRole("SUPPORT")).thenReturn(List.of(support));
        when(userRepository.findById(7L)).thenReturn(Optional.of(support));
        when(assignmentContext.assign(List.of(7), ticket)).thenReturn(7);

        assignmentService.autoAssignUnassignedTickets();

        assertSame(support, ticket.getAssignedTo());
        assertEquals(Ticket.TicketStatus.IN_PROGRESS, ticket.getStatus());
    }

    @Test
    void eachTeamHandlesItsOwnCategories() {
        assertEquals(List.of(Ticket.TicketCategory.ACADEMIC), Ticket.TicketCategory.handledBy(staff(1, "ACADEMIC")));
        assertEquals(List.of(Ticket.TicketCategory.IT_SERVICES, Ticket.TicketCategory.ADMINISTRATION),
                Ticket.TicketCategory.handledBy(staff(2, "SUPPORT")));
        assertEquals(List.of(), Ticket.TicketCategory.handledBy(staff(3, "STUDENT")));
    }

    @Test
    void resolvingRecordsWhenAndCannotBeDoneTwice() {
        User support = staff(7, "SUPPORT");
        Ticket ticket = ticket(Ticket.TicketCategory.IT_SERVICES);
        ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);

        assignmentService.resolveTicket(ticket, support);

        assertEquals(Ticket.TicketStatus.RESOLVED, ticket.getStatus());
        assertNotNull(ticket.getResolvedAt());
        verify(ticketHistoryService).logHistory(ticket, "Ticket Resolved", support, "Marked as resolved by support7");
        assertThrows(IllegalStateException.class, () -> assignmentService.resolveTicket(ticket, support));
    }

    @Test
    void resolvedTicketsCloseAfterAWeek() {
        Ticket old = ticket(Ticket.TicketCategory.IT_SERVICES);
        old.setStatus(Ticket.TicketStatus.RESOLVED);
        when(ticketRepository.findByStatusAndResolvedAtBefore(eq(Ticket.TicketStatus.RESOLVED), any()))
                .thenReturn(List.of(old));

        assignmentService.closeResolvedTickets();

        assertEquals(Ticket.TicketStatus.CLOSED, old.getStatus());
        verify(ticketRepository).save(old);
        verify(ticketHistoryService).logHistory(eq(old), eq("Ticket Closed"), isNull(), anyString());
    }

    @Test
    void unfinishedTicketsGoBackToTheQueueWhenSomeoneLeaves() {
        User support = staff(7, "SUPPORT");
        Ticket active = ticket(Ticket.TicketCategory.IT_SERVICES);
        active.setAssignedTo(support);
        active.setStatus(Ticket.TicketStatus.IN_PROGRESS);
        Ticket done = ticket(Ticket.TicketCategory.IT_SERVICES);
        done.setAssignedTo(support);
        done.setStatus(Ticket.TicketStatus.RESOLVED);
        when(ticketRepository.findByAssignedTo(support)).thenReturn(List.of(active, done));

        assignmentService.releaseTickets(support);

        assertNull(active.getAssignedTo());
        assertEquals(Ticket.TicketStatus.OPEN, active.getStatus());
        assertSame(support, done.getAssignedTo());
    }
}
