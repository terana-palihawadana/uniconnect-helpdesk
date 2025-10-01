package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.InternalNoteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

    // Academic Dashboard (all tickets without internal notes)
    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String status,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String priority,
                            @AuthenticationPrincipal UserDetails userDetails,
                            Model model) {

        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        model.addAttribute("currentUser", currentUser);

        List<Ticket> tickets;

        // Parse enums
        Ticket.TicketStatus statusEnum = (status != null && !status.isEmpty())
                ? Ticket.TicketStatus.valueOf(status)
                : null;
        Ticket.TicketCategory categoryEnum = (category != null && !category.isEmpty())
                ? Ticket.TicketCategory.valueOf(category)
                : null;
        Ticket.TicketPriority priorityEnum = (priority != null && !priority.isEmpty())
                ? Ticket.TicketPriority.valueOf(priority)
                : null;

        // Filtering logic
        if (statusEnum != null && categoryEnum != null && priorityEnum != null) {
            tickets = ticketRepository.findByStatusAndCategoryAndPriority(statusEnum, categoryEnum, priorityEnum);
        } else if (statusEnum != null && categoryEnum != null) {
            tickets = ticketRepository.findByStatusAndCategory(statusEnum, categoryEnum);
        } else if (statusEnum != null && priorityEnum != null) {
            tickets = ticketRepository.findByStatusAndPriority(statusEnum, priorityEnum);
        } else if (categoryEnum != null && priorityEnum != null) {
            tickets = ticketRepository.findByCategoryAndPriority(categoryEnum, priorityEnum);
        } else if (statusEnum != null) {
            tickets = ticketRepository.findByStatus(statusEnum);
        } else if (categoryEnum != null) {
            tickets = ticketRepository.findByCategory(categoryEnum);
        } else if (priorityEnum != null) {
            tickets = ticketRepository.findByPriority(priorityEnum);
        } else {
            tickets = ticketRepository.findAll();
        }

        // Stats
        long totalTickets = ticketRepository.count();
        long openTickets = ticketRepository.countByStatus(Ticket.TicketStatus.OPEN);
        long inProgressTickets = ticketRepository.countByStatus(Ticket.TicketStatus.IN_PROGRESS);
        long resolvedTickets = ticketRepository.countByStatus(Ticket.TicketStatus.RESOLVED);

        model.addAttribute("tickets", tickets);
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("openTickets", openTickets);
        model.addAttribute("inProgressTickets", inProgressTickets);
        model.addAttribute("resolvedTickets", resolvedTickets);

        return "academic-dashboard"; // dashboard does not include notes
    }

    // My Assigned Tickets
    @GetMapping("/my-assigned-tickets")
    public String myAssignedTickets(@AuthenticationPrincipal UserDetails userDetails,
                                    Model model) {
        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        if (currentUser == null) {
            throw new IllegalStateException("User not found");
        }
        model.addAttribute("currentUser", currentUser);

        List<Ticket> tickets = ticketRepository.findByAssignedTo(currentUser);

        // Map ticketId -> internal note count
        Map<Long, Long> notesCountMap = new HashMap<>();
        for (Ticket t : tickets) {
            long count = internalNoteService.countNotesForTicket(t);
            notesCountMap.put(t.getId(), count);
        }

        model.addAttribute("tickets", tickets);
        model.addAttribute("notesCountMap", notesCountMap);

        return "my-assigned-tickets"; // ✅ matches template file
    }

    // Assign Ticket
    @PostMapping("/tickets/assign/{id}")
    public String assignTicket(@PathVariable Long id,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            User staff = userRepository.findByUsername(userDetails.getUsername());
            if (staff == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/academic/dashboard";
            }

            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            ticket.setAssignedTo(staff);
            ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
            ticketRepository.save(ticket);

            redirectAttributes.addFlashAttribute("success", "Ticket assigned successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to assign ticket: " + e.getMessage());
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
            if (staff == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/academic/my-assigned-tickets";
            }

            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            if (ticket.getAssignedTo() == null || !ticket.getAssignedTo().getId().equals(staff.getId())) {
                redirectAttributes.addFlashAttribute("error", "You can only resolve your assigned tickets");
                return "redirect:/academic/my-assigned-tickets";
            }

            ticket.setStatus(Ticket.TicketStatus.RESOLVED);
            ticketRepository.save(ticket);

            redirectAttributes.addFlashAttribute("success", "Ticket resolved successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to resolve ticket: " + e.getMessage());
        }
        return "redirect:/academic/dashboard";
    }
}