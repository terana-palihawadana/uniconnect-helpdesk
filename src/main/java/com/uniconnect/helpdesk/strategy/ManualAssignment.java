package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ManualAssignment implements AssignmentStrategy {

    @Autowired
    private TicketRepository ticketRepository;

    @Override
    public int assignTicket(List<Integer> staffIds, Ticket ticket) {
        // Manual assignment handled by staff
        return -1;
    }

    public void assignByUser(User staff, Ticket ticket) {
        ticket.setAssignedTo(staff);
        ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
        ticketRepository.save(ticket);
    }
}
