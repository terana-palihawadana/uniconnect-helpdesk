package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssignmentStrategyTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private RoundRobinAssignment roundRobin;
    @InjectMocks private ManualAssignment manual;

    private static User staff(long id) {
        User u = new User();
        u.setId(id);
        u.setUsername("staff" + id);
        u.setRole("ACADEMIC");
        return u;
    }

    @Test
    void contextWithoutStrategyThrows() {
        AssignmentContext context = new AssignmentContext();
        assertThrows(IllegalStateException.class, () -> context.assign(List.of(1), new Ticket()));
    }

    @Test
    void contextDelegatesToSelectedStrategy() {
        AssignmentContext context = new AssignmentContext();
        context.setStrategy((staffIds, ticket) -> 42);
        assertEquals(42, context.assign(List.of(1, 2), new Ticket()));
    }

    @Test
    void roundRobinReturnsMinusOneWhenNoStaff() {
        assertEquals(-1, roundRobin.assignTicket(List.of(), new Ticket()));
        assertEquals(-1, roundRobin.assignTicket(null, new Ticket()));
        verifyNoInteractions(ticketRepository);
    }

    @Test
    void roundRobinCyclesThroughAllStaff() {
        when(userRepository.findById(anyLong())).thenAnswer(inv -> Optional.of(staff(inv.getArgument(0))));
        List<Integer> staffIds = List.of(1, 2, 3);

        Set<Integer> assigned = new HashSet<>();
        for (int i = 0; i < staffIds.size(); i++) {
            assigned.add(roundRobin.assignTicket(staffIds, new Ticket()));
        }

        assertEquals(Set.of(1, 2, 3), assigned, "each staff member gets one of three consecutive tickets");
    }

    @Test
    void roundRobinAssignsTicketAndMarksInProgress() {
        when(userRepository.findById(anyLong())).thenAnswer(inv -> Optional.of(staff(inv.getArgument(0))));
        Ticket ticket = new Ticket();

        int assignedId = roundRobin.assignTicket(List.of(7), ticket);

        assertEquals(7, assignedId);
        assertEquals(7L, ticket.getAssignedTo().getId());
        assertEquals(Ticket.TicketStatus.IN_PROGRESS, ticket.getStatus());
        verify(ticketRepository).save(any(Ticket.class));
    }

    @Test
    void manualStrategyLeavesChoiceToStaff() {
        assertEquals(-1, manual.assignTicket(List.of(1, 2), new Ticket()));
    }

    @Test
    void manualAssignByUserAssignsChosenStaff() {
        Ticket ticket = new Ticket();
        User chosen = staff(5);

        manual.assignByUser(chosen, ticket);

        assertSame(chosen, ticket.getAssignedTo());
        assertEquals(Ticket.TicketStatus.IN_PROGRESS, ticket.getStatus());
        verify(ticketRepository).save(any(Ticket.class));
    }
}
