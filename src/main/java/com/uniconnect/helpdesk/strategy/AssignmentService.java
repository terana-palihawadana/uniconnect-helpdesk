package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.SystemNoteService;
import com.uniconnect.helpdesk.service.TicketHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

// Created at startup even with lazy initialization, so the scheduled assignment runs
@Lazy(false)
@Service
public class AssignmentService {

    private static final Logger logger = LoggerFactory.getLogger(AssignmentService.class);

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AssignmentContext assignmentContext;

    @Autowired
    private RoundRobinAssignment roundRobinAssignment;

    @Autowired
    private ManualAssignment manualAssignment;

    @Autowired
    private TicketHistoryService ticketHistoryService;

    @Autowired
    private SystemNoteService systemNoteService;

    // Manual or Timed Auto Assignment
    public void assignTicket(Ticket ticket, User staff, boolean isManual) {
        if (ticket == null) throw new IllegalArgumentException("Ticket cannot be null");

        Duration age = Duration.between(ticket.getCreatedAt(), LocalDateTime.now());

        // Manual assignment (staff action)
        if (isManual || age.toHours() < 24) {
            if (ticket.getAssignedTo() != null) {
                throw new IllegalStateException("This ticket is already assigned to " + ticket.getAssignedTo().getUsername() + ".");
            }
            if (!ticket.isHandledBy(staff)) {
                throw new IllegalStateException("This type of ticket is handled by another team.");
            }
            assignmentContext.setStrategy(manualAssignment);
            manualAssignment.assignByUser(staff, ticket);
            ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
            ticketRepository.save(ticket);
            record(ticket, "Ticket Assigned", staff.getUsername() + " is now handling this ticket", staff);
            logger.info("Ticket {} claimed by {}", ticket.getTicketId(), staff.getUsername());
        }

        // Automatic Round-Robin (after 24h)
        else {
            assignmentContext.setStrategy(roundRobinAssignment);
            List<Integer> staffIds = userRepository.findByRole(ticket.getCategory().getStaffRole()).stream()
                    .map(u -> u.getId().intValue())
                    .collect(Collectors.toList());

            int assignedId = assignmentContext.assign(staffIds, ticket);
            if (assignedId != -1) {
                User assignedStaff = userRepository.findById((long) assignedId)
                        .orElseThrow(() -> new IllegalArgumentException("Staff not found"));
                ticket.setAssignedTo(assignedStaff);
                ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
                ticketRepository.save(ticket);
                record(ticket, "Ticket Assigned",
                        "Automatically assigned to " + assignedStaff.getUsername() + " after 24 hours", null);
                logger.info("Ticket {} assigned automatically to {}", ticket.getTicketId(), assignedStaff.getUsername());
            } else {
                logger.warn("No staff available to take ticket {}", ticket.getTicketId());
            }
        }
    }

    // Resolve
    public void resolveTicket(Ticket ticket, User staff) {
        if (ticket.isFinished()) {
            throw new IllegalStateException("This ticket is already " + ticket.getStatus().getLabel().toLowerCase() + ".");
        }
        ticket.setStatus(Ticket.TicketStatus.RESOLVED);
        ticket.setResolvedAt(LocalDateTime.now());
        ticketRepository.save(ticket);
        record(ticket, "Ticket Resolved", "Marked as resolved by " + staff.getUsername(), staff);
    }

    // Put a person's unfinished tickets back in the queue when they stop being staff
    public void releaseTickets(User staff) {
        for (Ticket ticket : ticketRepository.findByAssignedTo(staff)) {
            if (ticket.getStatus() != Ticket.TicketStatus.IN_PROGRESS) continue;
            ticket.setAssignedTo(null);
            ticket.setStatus(Ticket.TicketStatus.OPEN);
            ticketRepository.save(ticket);
            record(ticket, "Ticket Released", "Waiting for another staff member", null);
        }
    }

    // Show the change in the conversation and in the history (no actor means the system did it)
    private void record(Ticket ticket, String action, String message, User actor) {
        systemNoteService.createSystemNote(ticket, null, message, actor, SystemNote.NoteType.TICKET_STATUS);
        ticketHistoryService.logHistory(ticket, action, actor, message);
    }

    // Resolved tickets close once the student has had a week to reply
    @Scheduled(fixedRate = 3600000) // every hour
    public void closeResolvedTickets() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(Ticket.CLOSE_AFTER_DAYS);
        for (Ticket ticket : ticketRepository.findByStatusAndResolvedAtBefore(Ticket.TicketStatus.RESOLVED, cutoff)) {
            ticket.setStatus(Ticket.TicketStatus.CLOSED);
            ticketRepository.save(ticket);
            record(ticket, "Ticket Closed",
                    "Closed automatically " + Ticket.CLOSE_AFTER_DAYS + " days after it was resolved", null);
        }
    }

    // Background Auto Assignment Job
    @Scheduled(fixedRate = 300000) // every 5 minutes
    public void autoAssignUnassignedTickets() {
        List<Ticket> unassignedTickets = ticketRepository.findAll().stream()
                .filter(t -> t.getAssignedTo() == null && t.getStatus() == Ticket.TicketStatus.OPEN)
                .toList();

        for (Ticket t : unassignedTickets) {
            Duration age = Duration.between(t.getCreatedAt(), LocalDateTime.now());
            if (age.toHours() >= 24) {
                assignTicket(t, null, false);
            }
        }
    }
}
