package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.*;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/tickets")
public class TicketController {

    @Autowired private TicketService ticketService;
    @Autowired private UserRepository userRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private ReplyService replyService;
    @Autowired private SystemNoteService systemNoteService;
    @Autowired private TicketHistoryService ticketHistoryService;

    // Utility methods
    private boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() &&
                auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private boolean canAccess(Ticket ticket, User user) {
        return ticket.getSubmittedBy().getId().equals(user.getId()) ||
                (ticket.getAssignedTo() != null && ticket.getAssignedTo().getId().equals(user.getId()));
    }

    // Ticket Submission
    @GetMapping("/submit")
    public String showTicketForm(Model model) {
        if (!hasRole("STUDENT") && !hasRole("ACADEMIC") && !hasRole("SUPPORT")) return "redirect:/login";
        model.addAttribute("ticket", new Ticket());
        return "ticket-form";
    }

    @PostMapping("/submit")
    public String submitTicket(@ModelAttribute Ticket ticket,
                               @RequestParam(value = "attachment", required = false) MultipartFile file,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        if (userDetails == null) return "redirect:/login";
        try {
            User user = userRepository.findByUsername(userDetails.getUsername());
            Ticket savedTicket = ticketService.createTicket(ticket, user, file);
            ticketHistoryService.logHistory(savedTicket, "Ticket Created", user, "New ticket submitted");
            redirectAttributes.addFlashAttribute("success", "Ticket submitted successfully!");
            return "redirect:/tickets/my-tickets";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ticket submission failed: " + e.getMessage());
        }
        return "redirect:/tickets/submit";
    }

    // My Tickets
    @GetMapping("/my-tickets")
    public String myTickets(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) return "redirect:/login";
        User user = userRepository.findByUsername(userDetails.getUsername());
        Map<Long, Long> unread = replyService.countUnreadByTicket(user);
        model.addAttribute("tickets", ticketService.getUserTickets(user));
        model.addAttribute("unread", unread);
        model.addAttribute("unreadTotal", unread.values().stream().mapToLong(Long::longValue).sum());
        return "my-tickets";
    }

    @GetMapping("/details/{id}")
    public String viewTicketDetails(@PathVariable Long id,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        if (userDetails == null) return "redirect:/login";

        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketRepository.findById(id).orElse(null);

            if (ticket == null) {
                redirectAttributes.addFlashAttribute("error", "Invalid ticket ID.");
                return currentUser.hasRole("ADMIN") ? "redirect:/admin/tickets" : "redirect:/tickets/my-tickets";
            }

            // Allow ticket owner OR admin to view
            if (!ticket.getSubmittedBy().getId().equals(currentUser.getId()) && !currentUser.hasRole("ADMIN")) {
                redirectAttributes.addFlashAttribute("error", "You cannot view this ticket.");
                return currentUser.hasRole("ADMIN") ? "redirect:/admin/tickets" : "redirect:/tickets/my-tickets";
            }

            model.addAttribute("ticket", ticket);
            return "ticket-details";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error retrieving ticket: " + e.getMessage());
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            return currentUser.hasRole("ADMIN") ? "redirect:/admin/tickets" : "redirect:/tickets/my-tickets";
        }
    }
    // Edit Ticket
    @GetMapping("/edit/{id}")
    public String editTicket(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (userDetails == null) return "redirect:/login";
        User user = userRepository.findByUsername(userDetails.getUsername());
        Ticket ticket = ticketService.getTicketById(id, user);
        if (!ticket.isEditable()) {
            redirectAttributes.addFlashAttribute("error", Ticket.NOT_EDITABLE);
            return "redirect:/tickets/my-tickets";
        }
        model.addAttribute("ticket", ticket);
        return "ticket-edit";
    }

    @PostMapping("/edit/{id}")
    public String updateTicket(@PathVariable Long id,
                               @ModelAttribute Ticket ticket,
                               @RequestParam(value = "attachment", required = false) MultipartFile file,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            User user = userRepository.findByUsername(userDetails.getUsername());
            Ticket updated = ticketService.updateTicket(id, ticket, file, user);
            ticketHistoryService.logHistory(updated, "Ticket Updated", user, "Ticket details modified");
            redirectAttributes.addFlashAttribute("success", "Ticket updated successfully!");
            return "redirect:/tickets/my-tickets";
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/tickets/my-tickets";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ticket update failed: " + e.getMessage());
            return "redirect:/tickets/edit/" + id;
        }
    }

    // View Ticket Conversation
    @GetMapping("/view/{id}")
    public String viewTicket(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (userDetails == null) return "redirect:/login";

        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

        if (!canAccess(ticket, currentUser)) {
            redirectAttributes.addFlashAttribute("error", "Access denied to this ticket.");
            return "redirect:/tickets/my-tickets";
        }

        List<Object> timeline = new ArrayList<>();
        timeline.add(ticket);
        timeline.addAll(replyService.getRepliesForTicket(ticket));
        timeline.addAll(systemNoteService.getNotesForTicket(ticket));

        timeline.sort(Comparator.comparing(item -> {
            if (item instanceof Ticket t) return t.getCreatedAt();
            if (item instanceof Reply r) return r.getCreatedAt();
            if (item instanceof SystemNote s) return s.getCreatedAt();
            return LocalDateTime.MIN;
        }));

        ticket.setPersonalNotes(ticketService.getPersonalNotesForTicket(ticket, currentUser));

        model.addAttribute("ticket", ticket);
        model.addAttribute("timeline", timeline);
        model.addAttribute("newReply", new Reply());

        return "ticket-replies";
    }

    // Internal Notes (Staff only)
    @GetMapping("/internal-notes/{id}")
    public String viewInternalNotes(@PathVariable Long id,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        if (userDetails == null) return "redirect:/login";

        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        if (!currentUser.hasRole("STAFF")) {
            redirectAttributes.addFlashAttribute("error", "Access denied.");
            return "redirect:/tickets/my-tickets";
        }

        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

        if (ticket.getAssignedTo() == null || !ticket.getAssignedTo().getId().equals(currentUser.getId())) {
            redirectAttributes.addFlashAttribute("error", "You are not assigned to this ticket.");
            return "redirect:/tickets/my-tickets";
        }

        // Internal notes page is handled by InternalNoteController
        return "redirect:/internal-notes/ticket/" + ticket.getId();
    }

    // Delete Ticket
    @GetMapping("/delete/{id}")
    public String showDeleteConfirmation(@PathVariable Long id,
                                         @AuthenticationPrincipal UserDetails userDetails,
                                         Model model) {
        User user = userRepository.findByUsername(userDetails.getUsername());
        model.addAttribute("ticket", ticketService.getTicketById(id, user));
        return "ticket-delete-confirm";
    }

    @PostMapping("/delete/{id}")
    public String deleteTicket(@PathVariable Long id,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            User user = userRepository.findByUsername(userDetails.getUsername());
            ticketService.deleteTicket(id, user);

            redirectAttributes.addFlashAttribute("success", "Ticket deleted successfully!");
            return "redirect:/tickets/my-tickets";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ticket deletion failed: " + e.getMessage());
            return "redirect:/tickets/my-tickets";
        }
    }

    // Ticket Tracking (Students)
    @GetMapping("/tracking")
    public String ticketTracking(@AuthenticationPrincipal UserDetails userDetails,
                                 @RequestParam(required = false) String search,
                                 Model model) {
        if (userDetails == null || !hasRole("STUDENT")) return "redirect:/login";

        User user = userRepository.findByUsername(userDetails.getUsername());
        List<Ticket> tickets = ticketService.getUserTickets(user);

        if (search != null && !search.trim().isEmpty()) {
            String searchLower = search.toLowerCase().trim();
            tickets = tickets.stream()
                    .filter(t -> ticketService.getPersonalNotesForTicket(t, user).stream()
                            .anyMatch(n -> n.getNoteText().toLowerCase().contains(searchLower)))
                    .collect(Collectors.toList());
        }

        tickets.forEach(t -> t.setPersonalNotes(ticketService.getPersonalNotesForTicket(t, user)));

        model.addAttribute("tickets", tickets);
        model.addAttribute("search", search);
        return "ticket-tracking";
    }

    // Personal Notes
    @PostMapping("/add-note/{ticketId}")
    public String addPersonalNote(@PathVariable Long ticketId,
                                  @RequestParam String noteText,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  RedirectAttributes redirectAttributes) {
        try {
            User user = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketService.getTicketById(ticketId, user);
            ticketService.addPersonalNote(noteText, ticket, user);
            redirectAttributes.addFlashAttribute("success", "Personal note added successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to add note: " + e.getMessage());
        }
        return "redirect:/tickets/tracking";
    }

    // Edit Personal Note
    @PostMapping("/edit-note/{noteId}")
    public String editPersonalNote(@PathVariable Long noteId,
                                   @RequestParam String noteText,
                                   @AuthenticationPrincipal UserDetails userDetails,
                                   RedirectAttributes redirectAttributes) {
        try {
            User user = userRepository.findByUsername(userDetails.getUsername());
            ticketService.updatePersonalNote(noteId, noteText, user);
            redirectAttributes.addFlashAttribute("success", "Personal note updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update note: " + e.getMessage());
        }
        return "redirect:/tickets/tracking";
    }

    // Delete Personal Note
    @PostMapping("/delete-note/{noteId}")
    public String deletePersonalNote(@PathVariable Long noteId,
                                     @AuthenticationPrincipal UserDetails userDetails,
                                     RedirectAttributes redirectAttributes) {
        try {
            User user = userRepository.findByUsername(userDetails.getUsername());
            ticketService.deletePersonalNote(noteId, user);
            redirectAttributes.addFlashAttribute("success", "Personal note deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete note: " + e.getMessage());
        }
        return "redirect:/tickets/tracking";
    }

    // Ticket History
    @GetMapping("/history/{id}")
    public String viewTicketHistory(@PathVariable Long id,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    Model model) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

        if (!ticket.canView(userRepository.findByUsername(userDetails.getUsername()))) {
            throw new AccessDeniedException("You cannot access this ticket.");
        }

        model.addAttribute("ticket", ticket);
        model.addAttribute("history", ticketHistoryService.getHistoryForTicket(ticket));
        return "ticket-history";
    }
}