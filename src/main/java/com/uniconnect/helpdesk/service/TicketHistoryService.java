package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.TicketHistory;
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

    // ==================== LOG HISTORY ENTRY ====================
    @Transactional
    public TicketHistory logHistory(Ticket ticket, String action, String performedBy, String details) {
        TicketHistory history = new TicketHistory();
        history.setTicket(ticket);
        history.setAction(action);
        history.setPerformedBy(performedBy);
        history.setDetails(details);
        // createdAt is automatically handled by entity's @PrePersist
        return historyRepository.save(history);
    }

    // ==================== GET HISTORY FOR A TICKET ====================
    public List<TicketHistory> getHistoryForTicket(Ticket ticket) {
        return historyRepository.findByTicketOrderByCreatedAtAsc(ticket);
    }
}
