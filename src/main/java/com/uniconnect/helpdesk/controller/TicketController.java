package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.TicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.InitBinder;
 // ✅ MISSING IMPORT
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
 // For LocalDateTime handling
import java.io.IOException;
import java.time.LocalDateTime; // ✅ MISSING IMPORT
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

            // Set createdAt and status if not set
            if (ticket.getCreatedAt() == null) {
                ticket.setCreatedAt(LocalDateTime.now()); // ✅ Now works with import
            }
            if (ticket.getStatus() == null) {
                ticket.setStatus(Ticket.TicketStatus.OPEN);
            }

            Ticket savedTicket = ticketService.createTicket(ticket, user, file);
            redirectAttributes.addFlashAttribute("success",
                    "Ticket submitted successfully! Your ticket ID: " + savedTicket.getTicketId());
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
    public String viewMyTickets(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        try {
            if (userDetails == null) {
                return "redirect:/login";
            }

            User user = userRepository.findByUsername(userDetails.getUsername());
            if (user == null) {
                return "redirect:/login";
            }

            // Use repository method directly
            List<Ticket> tickets = ticketRepository.findUserTicketsOrderByDate(user);
            model.addAttribute("tickets", tickets);

            return "my-tickets";
        } catch (Exception e) {
            model.addAttribute("error", "Unable to load tickets: " + e.getMessage());
            return "my-tickets";
        }
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id,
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
            return "redirect:/tickets/my-tickets?error=Unable to load ticket for editing: " + e.getMessage();
        }
    }

    @PostMapping("/edit/{id}")
    public String updateTicket(@PathVariable Long id,
                               @RequestParam String title,
                               @RequestParam String description,
                               @RequestParam String category,
                               @RequestParam String priority,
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

            // Create updated ticket object
            Ticket updatedTicket = new Ticket();
            updatedTicket.setTitle(title);
            updatedTicket.setDescription(description);
            updatedTicket.setCategory(Ticket.TicketCategory.valueOf(category.toUpperCase()));
            updatedTicket.setPriority(Ticket.TicketPriority.valueOf(priority.toUpperCase()));
            updatedTicket.setUpdatedAt(LocalDateTime.now()); // ✅ Now works with import

            Ticket savedTicket = ticketService.updateTicket(id, updatedTicket, file, user);

            redirectAttributes.addFlashAttribute("success", "Ticket updated successfully!");
            return "redirect:/tickets/view/" + savedTicket.getId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Invalid category or priority selected");
            return "redirect:/tickets/edit/" + id;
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


    @GetMapping("/test-css")
    public String testCss() {
        return "test-css"; // Return template name instead of raw HTML
    }
}