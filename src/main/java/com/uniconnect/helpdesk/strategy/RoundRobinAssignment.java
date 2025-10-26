package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RoundRobinAssignment implements AssignmentStrategy {

    private static int index = 0;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    public int assignTicket(List<Integer> staffIds, Ticket ticket) {
        if (staffIds == null || staffIds.isEmpty()) return -1;

        int assignedId = staffIds.get(index % staffIds.size());
        index++;

        ticket.setAssignedTo(userRepository.findById((long) assignedId).orElse(null));
        ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
        ticketRepository.save(ticket);

        return assignedId;
    }
}
