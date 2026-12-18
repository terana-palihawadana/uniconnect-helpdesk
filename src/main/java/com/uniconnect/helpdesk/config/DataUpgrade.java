package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Brings rows saved by older versions of the app up to date. Runs on startup and does nothing
 * once everything has been updated.
 */
@Component
public class DataUpgrade implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataUpgrade.class);

    private final TicketRepository ticketRepository;

    public DataUpgrade(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        renumberTickets();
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
}
