package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.TicketHistory;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketHistoryRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Brings rows saved by older versions of the app up to date. Runs on startup and does nothing
 * once everything has been updated.
 */
@Component
public class DataUpgrade implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataUpgrade.class);

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public DataUpgrade(TicketRepository ticketRepository, TicketHistoryRepository historyRepository,
                       UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        renumberTickets();
        startClosingCountdown();
        linkHistoryToAccounts();
    }

    // Tickets numbered like TKT-1797552475641-401A6F9E get a number like UC-2026-0042
    void renumberTickets() {
        List<Ticket> oldTickets = ticketRepository.findByTicketIdStartingWith("TKT-");
        for (Ticket ticket : oldTickets) {
            ticket.setTicketId(Ticket.readableId(ticket.getCreatedAt().getYear(), ticket.getId()));
        }
        if (!oldTickets.isEmpty()) {
            ticketRepository.saveAll(oldTickets);
            logger.info("Gave {} older tickets a readable number.", oldTickets.size());
        }
    }

    // Tickets resolved before resolvedAt existed get the full week from now
    void startClosingCountdown() {
        List<Ticket> resolved = ticketRepository.findByStatusAndResolvedAtIsNull(Ticket.TicketStatus.RESOLVED);
        LocalDateTime now = LocalDateTime.now();
        resolved.forEach(ticket -> ticket.setResolvedAt(now));
        ticketRepository.saveAll(resolved);
    }

    // History used to keep only the username as text; link it to the account that still has that name
    void linkHistoryToAccounts() {
        List<TicketHistory> changed = new ArrayList<>();
        List<String> notPeople = List.of(TicketHistory.SYSTEM, User.FORMER_STAFF);
        for (TicketHistory entry : historyRepository.findByUserIsNullAndPerformedByNotIn(notPeople)) {
            User user = userRepository.findByUsername(entry.getPerformedBy());
            if (user != null) {
                entry.setUser(user);
            } else {
                entry.setPerformedBy(User.FORMER_STAFF);
            }
            changed.add(entry);
        }
        if (!changed.isEmpty()) {
            historyRepository.saveAll(changed);
            logger.info("Linked {} ticket history entries to their accounts.", changed.size());
        }
    }
}
