package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.strategy.AssignmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final TicketService ticketService;
    private final AssignmentService assignmentService;

    public AccountService(UserRepository userRepository, TicketRepository ticketRepository,
                          TicketService ticketService, AssignmentService assignmentService) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.assignmentService = assignmentService;
    }

    // Their own tickets go with the account; tickets they were handling go back to the queue.
    // User.preRemove keeps what they wrote on other people's tickets.
    @Transactional
    public void deleteAccount(User user) {
        for (Ticket ticket : ticketRepository.findBySubmittedBy(user)) {
            ticketService.deleteTicket(ticket.getId(), user);
        }
        assignmentService.releaseTickets(user);
        userRepository.delete(user);
    }
}
