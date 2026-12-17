package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.strategy.AssignmentService;
import com.uniconnect.helpdesk.service.InternalNoteService;
import com.uniconnect.helpdesk.service.ReplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/academic")
public class AcademicDashboardController {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternalNoteService internalNoteService;

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private ReplyService replyService;


    // Dashboard Overview
    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String status,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String priority,
                            @AuthenticationPrincipal UserDetails userDetails,
                            Model model) {

        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        model.addAttribute("currentUser", currentUser);

        // Staff see the types of ticket they handle, plus any already assigned to them
        List<Ticket> queue = ticketRepository.findAll().stream()
                .filter(t -> t.isHandledBy(currentUser) || t.isAssignedTo(currentUser))
                .sorted(Comparator.comparing(Ticket::getCreatedAt).reversed())
                .toList();

        List<Ticket> tickets = queue.stream()
                .filter(t -> status == null || status.isEmpty() || t.getStatus().name().equals(status))
                .filter(t -> category == null || category.isEmpty() || t.getCategory().name().equals(category))
                .filter(t -> priority == null || priority.isEmpty()
                        || (t.getPriority() != null && t.getPriority().name().equals(priority)))
                .toList();

        model.addAttribute("tickets", tickets);
        model.addAttribute("categories", queue.stream().map(Ticket::getCategory).distinct().sorted().toList());
        model.addAttribute("totalTickets", queue.size());
        model.addAttribute("openTickets", countStatus(queue, Ticket.TicketStatus.OPEN));
        model.addAttribute("inProgressTickets", countStatus(queue, Ticket.TicketStatus.IN_PROGRESS));
        model.addAttribute("resolvedTickets", countStatus(queue, Ticket.TicketStatus.RESOLVED));

        // Unclaimed tickets: how long they have waited, and the hours left before automatic assignment
        LocalDateTime now = LocalDateTime.now();
        Map<Long, String> waited = new HashMap<>();
        Map<Long, Long> hoursToAuto = new HashMap<>();
        for (Ticket t : queue) {
            if (t.getStatus() == Ticket.TicketStatus.RESOLVED) continue;
            Duration age = Duration.between(t.getCreatedAt(), now);
            waited.put(t.getId(), describe(age));
            if (t.getAssignedTo() == null) {
                hoursToAuto.put(t.getId(), Math.max(0, AUTO_ASSIGN_HOURS - age.toHours()));
            }
        }
        Map<Long, Long> unread = replyService.countUnreadByTicket(currentUser);
        model.addAttribute("waited", waited);
        model.addAttribute("hoursToAuto", hoursToAuto);
        model.addAttribute("autoSoon", hoursToAuto.values().stream().filter(h -> h < AUTO_SOON_HOURS).count());
        model.addAttribute("unclaimed", hoursToAuto.size());
        model.addAttribute("assignedToMe", queue.stream()
                .filter(t -> t.isAssignedTo(currentUser) && t.getStatus() == Ticket.TicketStatus.IN_PROGRESS).count());
        model.addAttribute("unreadTotal", unread.values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("teamLabel", currentUser.hasRole("ACADEMIC") ? "Academic tickets" : "IT and administration tickets");

        return "academic-dashboard"; // dashboard does NOT include notes
    }

    // Matches the 24 hours in AssignmentService; under 6 hours left counts as soon
    private static final long AUTO_ASSIGN_HOURS = 24;
    private static final long AUTO_SOON_HOURS = 6;

    private static String describe(Duration age) {
        long hours = age.toHours();
        if (hours < 1) return Math.max(1, age.toMinutes()) + " min";
        if (hours < 24) return hours + (hours == 1 ? " hour" : " hours");
        long days = age.toDays();
        return days + (days == 1 ? " day" : " days");
    }

    private static long countStatus(List<Ticket> tickets, Ticket.TicketStatus status) {
        return tickets.stream().filter(t -> t.getStatus() == status).count();
    }

    // My Assigned Tickets
    @GetMapping("/my-assigned-tickets")
    public String myAssignedTickets(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        model.addAttribute("currentUser", currentUser);

        List<Ticket> tickets = ticketRepository.findByAssignedToOrderByCreatedAtDesc(currentUser);

        Map<Long, Long> notesCountMap = new HashMap<>();
        for (Ticket t : tickets) {
            long count = internalNoteService.countNotesForTicket(t);
            notesCountMap.put(t.getId(), count);
        }

        model.addAttribute("tickets", tickets);
        model.addAttribute("notesCountMap", notesCountMap);
        Map<Long, Long> unread = replyService.countUnreadByTicket(currentUser);
        model.addAttribute("unread", unread);
        model.addAttribute("unreadTotal", unread.values().stream().mapToLong(Long::longValue).sum());

        return "my-assigned-tickets";
    }

    // Assign Ticket (Manual or Auto)
    @PostMapping("/tickets/assign/{id}")
    public String assignTicket(@PathVariable Long id,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            User staff = userRepository.findByUsername(userDetails.getUsername());
            if (staff == null) {
                redirectAttributes.addFlashAttribute("error", "User not found.");
                return "redirect:/academic/dashboard";
            }

            assignmentService.assignTicket(ticket, staff, true);
            redirectAttributes.addFlashAttribute("success", "The ticket is now yours. Open its conversation to reply.");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Assignment failed: " + e.getMessage());
        }

        return "redirect:/academic/dashboard";
    }

    // Resolve Ticket
    @PostMapping("/tickets/resolve/{id}")
    public String resolveTicket(@PathVariable Long id,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            User staff = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            if (ticket.getAssignedTo() == null ||
                    !ticket.getAssignedTo().getId().equals(staff.getId())) {
                redirectAttributes.addFlashAttribute("error",
                        "You can only resolve your assigned tickets.");
                return "redirect:/academic/my-assigned-tickets";
            }

            assignmentService.resolveTicket(ticket, staff);
            redirectAttributes.addFlashAttribute("success", "Ticket resolved successfully.");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Failed to resolve ticket: " + e.getMessage());
        }

        return "redirect:/academic/dashboard";
    }
}
