package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.TicketHistory;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketHistoryRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TicketHistoryService {

    private final TicketHistoryRepository historyRepository;

    public TicketHistoryService(TicketHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    // Log history entry; no actor means the system did it
    @Transactional
    public TicketHistory logHistory(Ticket ticket, String action, User actor, String details) {
        TicketHistory history = new TicketHistory();
        history.setTicket(ticket);
        history.setAction(action);
        history.setUser(actor);
        history.setPerformedBy(actor == null ? TicketHistory.SYSTEM : actor.getUsername());
        history.setDetails(details);
        // createdAt is automatically handled by entity's @PrePersist
        return historyRepository.save(history);
    }

    // Get history for a ticket
    public List<TicketHistory> getHistoryForTicket(Ticket ticket) {
        return historyRepository.findByTicketOrderByCreatedAtAsc(ticket);
    }
}
