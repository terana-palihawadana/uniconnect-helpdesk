package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AssignmentService {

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

    // Manual or Timed Auto Assignment
    public void assignTicket(Ticket ticket, User staff, boolean isManual) {
        if (ticket == null) throw new IllegalArgumentException("Ticket cannot be null");

        Duration age = Duration.between(ticket.getCreatedAt(), LocalDateTime.now());

        // Manual assignment (staff action)
        if (isManual || age.toHours() < 24) {
            assignmentContext.setStrategy(manualAssignment);
            manualAssignment.assignByUser(staff, ticket);
            ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
            ticketRepository.save(ticket);
            System.out.println("[ManualAssign] Ticket " + ticket.getTicketId() +
                    " assigned to " + staff.getUsername());
        }

        // Automatic Round-Robin (after 24h)
        else {
            assignmentContext.setStrategy(roundRobinAssignment);
            List<Integer> staffIds = userRepository.findByRole("ACADEMIC").stream()
                    .map(u -> u.getId().intValue())
                    .collect(Collectors.toList());

            int assignedId = assignmentContext.assign(staffIds, ticket);
            if (assignedId != -1) {
                User assignedStaff = userRepository.findById((long) assignedId)
                        .orElseThrow(() -> new IllegalArgumentException("Staff not found"));
                ticket.setAssignedTo(assignedStaff);
                ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
                ticketRepository.save(ticket);
                System.out.println("[AutoAssign] Ticket " + ticket.getTicketId() +
                        " auto-assigned to " + assignedStaff.getUsername());
            } else {
                System.out.println("[AutoAssign] No eligible staff found for " + ticket.getTicketId());
            }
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
