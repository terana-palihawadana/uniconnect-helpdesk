package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student")
public class StudentDashboardController {

    private static final Logger logger = LoggerFactory.getLogger(StudentDashboardController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @GetMapping("/dashboard")
    public String studentDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        logger.info("Accessing student dashboard for user: {}", userDetails != null ? userDetails.getUsername() : "NULL");

        // ✅ FIXED: Comprehensive null checks and error handling
        try {
            // Check if user is authenticated
            if (userDetails == null) {
                logger.warn("No authenticated user found - redirecting to login");
                model.addAttribute("error", "Please log in to access the dashboard");
                return "redirect:/login?role=STUDENT";
            }

            String username = userDetails.getUsername();
            logger.info("Loading dashboard data for username: {}", username);

            // Find user
            User user = userRepository.findByUsername(username);
            if (user == null) {
                logger.error("User not found for username: {}", username);
                model.addAttribute("error", "User not found. Please log in again.");
                return "redirect:/login?role=STUDENT";
            }

            logger.info("Found user: {} with ID: {}", user.getUsername(), user.getId());

            // ✅ FIXED: Get tickets with proper error handling
            List<Ticket> userTickets = ticketRepository.findBySubmittedBy(user);
            logger.info("Found {} tickets for user {}", userTickets.size(), username);

            // Calculate statistics
            long totalTickets = userTickets != null ? userTickets.size() : 0;
            long openTickets = 0;
            long inProgressTickets = 0;
            long resolvedTickets = 0;
            long closedTickets = 0;

            if (userTickets != null && !userTickets.isEmpty()) {
                openTickets = userTickets.stream()
                        .filter(t -> t.getStatus() != null && t.getStatus() == Ticket.TicketStatus.OPEN)
                        .count();
                inProgressTickets = userTickets.stream()
                        .filter(t -> t.getStatus() != null && t.getStatus() == Ticket.TicketStatus.IN_PROGRESS)
                        .count();
                resolvedTickets = userTickets.stream()
                        .filter(t -> t.getStatus() != null && t.getStatus() == Ticket.TicketStatus.RESOLVED)
                        .count();
                closedTickets = userTickets.stream()
                        .filter(t -> t.getStatus() != null && t.getStatus() == Ticket.TicketStatus.CLOSED)
                        .count();
            }

            // Get recent tickets
            List<Ticket> recentTickets = List.of(); // Default empty list
            try {
                List<Ticket> allTickets = ticketRepository.findUserTicketsOrderByDate(user);
                if (allTickets != null) {
                    recentTickets = allTickets.stream()
                            .limit(5)
                            .collect(Collectors.toList());
                }
                logger.info("Loaded {} recent tickets", recentTickets.size());
            } catch (Exception e) {
                logger.error("Error loading recent tickets: {}", e.getMessage());
                recentTickets = List.of();
            }

            // Add attributes to model
            model.addAttribute("totalTickets", totalTickets);
            model.addAttribute("openTickets", openTickets);
            model.addAttribute("inProgressTickets", inProgressTickets);
            model.addAttribute("resolvedTickets", resolvedTickets);
            model.addAttribute("closedTickets", closedTickets);
            model.addAttribute("recentTickets", recentTickets);
            model.addAttribute("username", username);
            model.addAttribute("user", user);

            logger.info("Student dashboard loaded successfully for user: {}", username);
            return "student-dashboard";

        } catch (Exception e) {
            logger.error("Error loading student dashboard: {}", e.getMessage(), e);
            model.addAttribute("error", "Failed to load dashboard. Please try again.");
            model.addAttribute("totalTickets", 0);
            model.addAttribute("openTickets", 0);
            model.addAttribute("inProgressTickets", 0);
            model.addAttribute("resolvedTickets", 0);
            model.addAttribute("recentTickets", List.of());
            return "student-dashboard";
        }
    }
}