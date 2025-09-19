package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.PersonalNote; // NEW IMPORT
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.TicketService;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/tickets")
public class TicketController {

    @Autowired
    private TicketService ticketService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    private boolean hasRole(String role) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return false;
            }
            return authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + role));
        } catch (Exception e) {
            return false;
        }
    }

    @GetMapping("/submit")
    public String showTicketForm(Model model) {
        // Only allow students and academic staff to submit tickets
        if (!hasRole("STUDENT") && !hasRole("ACADEMIC")) {
            return "redirect:/student/home"; // or appropriate dashboard
        }

        model.addAttribute("ticket", new Ticket());
        return "ticket-form";
    }

    @PostMapping("/submit")
    public String submitTicket(@ModelAttribute Ticket ticket,
                               @RequestParam(value = "attachment", required = false) MultipartFile file,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            // Check if user has permission to submit tickets
            if (!hasRole("STUDENT") && !hasRole("ACADEMIC")) {
                redirectAttributes.addFlashAttribute("error", "You do not have permission to submit tickets");
                return "redirect:/student/home"; // or admin/academic dashboard
            }

            if (userDetails == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/login";
            }

            ticketService.createTicket(ticket, user, file);

            redirectAttributes.addFlashAttribute("success", "Ticket submitted successfully!");
            return "redirect:/tickets/my-tickets";
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("error", "File upload failed: " + e.getMessage());
            return "redirect:/tickets/submit";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ticket submission failed: " + e.getMessage());
            return "redirect:/tickets/submit";
        }
    }

    @GetMapping("/my-tickets")
    public String myTickets(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        try {
            if (userDetails == null) {
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                return "redirect:/login";
            }

            List<Ticket> tickets = ticketService.getUserTickets(user);
            model.addAttribute("tickets", tickets);
            return "my-tickets";
        } catch (Exception e) {
            model.addAttribute("error", "Failed to load tickets: " + e.getMessage());
            return "my-tickets";
        }
    }

    @GetMapping("/edit/{id}")
    public String editTicket(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model) {
        try {
            if (userDetails == null) {
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                return "redirect:/login";
            }

            Ticket ticket = ticketService.getTicketById(id, user);
            model.addAttribute("ticket", ticket);
            return "ticket-edit";
        } catch (Exception e) {
            model.addAttribute("error", "Failed to load ticket: " + e.getMessage());
            return "ticket-edit";
        }
    }

    @PostMapping("/edit/{id}")
    public String updateTicket(@PathVariable Long id,
                               @ModelAttribute Ticket ticket,
                               @RequestParam(value = "attachment", required = false) MultipartFile file,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            if (userDetails == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/login";
            }

            ticketService.updateTicket(id, ticket, file, user);

            redirectAttributes.addFlashAttribute("success", "Ticket updated successfully!");
            return "redirect:/tickets/my-tickets";
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("error", "File upload failed: " + e.getMessage());
            return "redirect:/tickets/edit/" + id;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ticket update failed: " + e.getMessage());
            return "redirect:/tickets/edit/" + id;
        }
    }

    @GetMapping("/view/{id}")
    public String viewTicket(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model) {
        try {
            if (userDetails == null) {
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                return "redirect:/login";
            }

            Ticket ticket = ticketService.getTicketById(id, user);
            model.addAttribute("ticket", ticket);
            return "ticket-details";
        } catch (Exception e) {
            return "redirect:/tickets/my-tickets?error=" + e.getMessage();
        }
    }

    @GetMapping("/delete/{id}")
    public String showDeleteConfirmation(@PathVariable Long id,
                                         @AuthenticationPrincipal UserDetails userDetails,
                                         Model model) {
        try {
            if (userDetails == null) {
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                return "redirect:/login";
            }

            Ticket ticket = ticketService.getTicketById(id, user);
            model.addAttribute("ticket", ticket);
            return "ticket-delete-confirm";
        } catch (Exception e) {
            return "redirect:/tickets/my-tickets?error=" + e.getMessage();
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteTicket(@PathVariable Long id,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            if (userDetails == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/login";
            }

            ticketService.deleteTicket(id, user);

            redirectAttributes.addFlashAttribute("success", "Ticket deleted successfully!");
            return "redirect:/tickets/my-tickets";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ticket deletion failed: " + e.getMessage());
            return "redirect:/tickets/my-tickets";
        }
    }

    // NEW: Ticket Tracking Page
    @GetMapping("/tracking")
    public String ticketTracking(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        try {
            if (userDetails == null || !hasRole("STUDENT")) {
                model.addAttribute("error", "Access denied. Student role required.");
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                return "redirect:/login";
            }

            List<Ticket> tickets = ticketService.getUserTickets(user);

            // For each ticket, load personal notes
            for (Ticket ticket : tickets) {
                List<PersonalNote> notes = ticketService.getPersonalNotesForTicket(ticket, user);
                ticket.setPersonalNotes(notes); // Assuming you add a List<PersonalNote> field to Ticket entity with @Transient if needed
            }

            model.addAttribute("tickets", tickets);
            return "ticket-tracking";
        } catch (Exception e) {
            model.addAttribute("error", "Failed to load ticket tracking: " + e.getMessage());
            return "ticket-tracking";
        }
    }

    // NEW: Add Personal Note
    @PostMapping("/add-note/{ticketId}")
    public String addPersonalNote(@PathVariable Long ticketId,
                                  @RequestParam String noteText,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  RedirectAttributes redirectAttributes) {
        try {
            if (userDetails == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/login";
            }

            Ticket ticket = ticketService.getTicketById(ticketId, user);
            ticketService.addPersonalNote(noteText, ticket, user);

            redirectAttributes.addFlashAttribute("success", "Personal note added successfully!");
            return "redirect:/tickets/tracking";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to add note: " + e.getMessage());
            return "redirect:/tickets/tracking";
        }
    }


    @GetMapping("/test-css")
    public String testCss() {
        return "test-css"; // Return template name instead of raw HTML
    }
}