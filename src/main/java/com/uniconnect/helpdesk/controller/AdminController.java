package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketHistoryRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.AccountService;
import com.uniconnect.helpdesk.service.PasswordRules;
import com.uniconnect.helpdesk.service.TicketService;
import com.uniconnect.helpdesk.strategy.AssignmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Set<String> ROLES = Set.of("STUDENT", "SUPPORT", "ACADEMIC", "ADMIN");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private TicketHistoryRepository ticketHistoryRepository;

    @Autowired
    public AdminController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Dashboard
    @GetMapping("/home")
    public String dashboard(Model model) {
        List<Ticket> tickets = ticketRepository.findAll();
        long open = tickets.stream().filter(t -> t.getStatus() == Ticket.TicketStatus.OPEN).count();
        long inProgress = tickets.stream().filter(t -> t.getStatus() == Ticket.TicketStatus.IN_PROGRESS).count();
        long finished = tickets.size() - open - inProgress;

        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("openTickets", open);
        model.addAttribute("inProgressTickets", inProgress);
        model.addAttribute("resolvedPercent", tickets.isEmpty() ? 0 : Math.round(finished * 100.0 / tickets.size()));
        model.addAttribute("activity", ticketHistoryRepository.findTop10ByOrderByCreatedAtDesc());
        // Without support staff nobody can answer IT and administration tickets
        model.addAttribute("noSupportStaff", userRepository.findByRole("SUPPORT").isEmpty());
        model.addAttribute("noAcademicStaff", userRepository.findByRole("ACADEMIC").isEmpty());
        return "admin-dashboard";
    }

    // Display all users
    @GetMapping("/users")
    public String manageUsers(Model model, Authentication authentication) {
        try {
            if (authentication == null || !authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                model.addAttribute("error", "Access denied. Administrator privileges required.");
                return "redirect:/login";
            }

            List<User> users = userRepository.findAll();

            model.addAttribute("users", users);
            model.addAttribute("currentUser", authentication.getName());
            model.addAttribute("totalUsers", users.size());
            model.addAttribute("currentUserId", getCurrentUserId(authentication));

            return "admin-users";

        } catch (Exception e) {
            System.err.println("Error in manageUsers: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Failed to load users: " + e.getMessage());
            return "admin-users";
        }
    }

    // Search users
    @GetMapping("/users/search")
    public String searchUsers(@RequestParam(required = false) String keyword,
                              Model model, Authentication authentication) {
        try {
            if (authentication == null || !authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                model.addAttribute("error", "Access denied. Administrator privileges required.");
                return "redirect:/login";
            }

            List<User> users;
            if (keyword != null && !keyword.trim().isEmpty()) {
                final String searchKeyword = keyword.trim().toLowerCase(); // Create a final variable
                users = userRepository.findAll().stream()
                        .filter(user -> user.getUsername().toLowerCase().contains(searchKeyword)
                                || user.getEmail().toLowerCase().contains(searchKeyword)
                                || user.getRole().toLowerCase().contains(searchKeyword))
                        .collect(Collectors.toList());
            } else {
                users = userRepository.findAll();
            }

            model.addAttribute("users", users);
            model.addAttribute("currentUser", authentication.getName());
            model.addAttribute("totalUsers", users.size());
            model.addAttribute("currentUserId", getCurrentUserId(authentication));
            return "admin-users";
        } catch (Exception e) {
            System.err.println("Error in searchUsers: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Failed to search users: " + e.getMessage());
            return "admin-users";
        }
    }

    // Create new user
    @PostMapping("/users/create")
    public String createUser(@RequestParam String username,
                             @RequestParam String email,
                             @RequestParam String password,
                             @RequestParam String role,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            if (authentication == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            // Validate inputs
            if (username == null || username.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Username is required");
                return "redirect:/admin/users";
            }

            if (email == null || email.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Email is required");
                return "redirect:/admin/users";
            }

            if (password == null || password.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Password is required");
                return "redirect:/admin/users";
            }

            String passwordProblem = PasswordRules.problem(password, username);
            if (passwordProblem != null) {
                redirectAttributes.addFlashAttribute("error", passwordProblem);
                return "redirect:/admin/users";
            }

            if (role == null || !ROLES.contains(role)) {
                redirectAttributes.addFlashAttribute("error", "Valid role is required");
                return "redirect:/admin/users";
            }

            username = username.trim();
            email = email.trim();

            // Check duplicates
            if (userRepository.findByUsername(username) != null) {
                redirectAttributes.addFlashAttribute("error", "Username '" + username + "' already exists");
                return "redirect:/admin/users";
            }

            if (userRepository.findByEmail(email) != null) {
                redirectAttributes.addFlashAttribute("error", "Email '" + email + "' already registered");
                return "redirect:/admin/users";
            }

            // Create and save user
            User newUser = new User();
            newUser.setUsername(username);
            newUser.setEmail(email);
            newUser.setRole(role);
            newUser.setPassword(passwordEncoder.encode(password));

            userRepository.save(newUser);

            redirectAttributes.addFlashAttribute("success",
                    "User '" + username + "' created successfully with role '" + role + "'!");

            System.out.println("Admin " + authentication.getName() + " created user: " + username + " (" + role + ")");

        } catch (Exception e) {
            System.err.println("Error creating user: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "The user could not be created. Please try again.");
        }

        return "redirect:/admin/users";
    }

    // Helper method
    private Long getCurrentUserId(Authentication authentication) {
        if (authentication == null) return null;
        User currentUser = userRepository.findByUsername(authentication.getName());
        return currentUser != null ? currentUser.getId() : null;
    }
    // Add this method to AdminController.java
    @GetMapping("/tickets")
    public String manageTickets(Model model, Authentication authentication) {
        try {
            if (authentication == null || !authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                model.addAttribute("error", "Access denied. Administrator privileges required.");
                return "redirect:/login";
            }

            // All tickets, newest first
            List<Ticket> tickets = ticketRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));

            model.addAttribute("tickets", tickets);
            model.addAttribute("currentUser", authentication.getName());
            model.addAttribute("totalTickets", tickets.size());

            return "admin-tickets";

        } catch (Exception e) {
            System.err.println("Error in manageTickets: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Failed to load tickets: " + e.getMessage());
            return "admin-tickets";
        }
    }

    // Add admin ticket deletion endpoint
    @PostMapping("/tickets/delete/{id}")
    public String deleteTicketAdmin(@PathVariable Long id,
                                    Authentication authentication,
                                    RedirectAttributes redirectAttributes) {
        try {
            if (authentication == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Ticket not found"));

            // Admin can delete any ticket without ownership check
            ticketService.deleteTicket(id, ticket.getSubmittedBy()); // Use existing service method

            redirectAttributes.addFlashAttribute("success",
                    "Ticket '" + ticket.getTicketId() + "' deleted successfully!");

            System.out.println("Admin " + authentication.getName() + " deleted ticket: " + ticket.getTicketId());

        } catch (Exception e) {
            System.err.println("Error deleting ticket: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Failed to delete ticket: " + e.getMessage());
        }

        return "redirect:/admin/tickets";
    }
    // Admin-specific ticket details view
    @GetMapping("/tickets/details/{id}")
    public String viewTicketDetailsAdmin(@PathVariable Long id,
                                         Model model,
                                         Authentication authentication,
                                         RedirectAttributes redirectAttributes) {
        try {
            if (authentication == null || !authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                redirectAttributes.addFlashAttribute("error", "Access denied. Administrator privileges required.");
                return "redirect:/login";
            }

            Ticket ticket = ticketRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            model.addAttribute("ticket", ticket);
            return "admin-ticket-details";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error retrieving ticket: " + e.getMessage());
            return "redirect:/admin/tickets";
        }
    }

    // Update user role
    @PostMapping("/users/update-role/{id}")
    public String updateUserRole(@PathVariable Long id,
                                 @RequestParam String newRole,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        try {
            if (authentication == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            // Get current admin user
            User currentAdmin = userRepository.findByUsername(authentication.getName());
            if (currentAdmin == null) {
                redirectAttributes.addFlashAttribute("error", "Admin user not found");
                return "redirect:/admin/users";
            }

            // Find target user
            User targetUser = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));

            // Prevent self-role change
            if (targetUser.getId().equals(currentAdmin.getId())) {
                redirectAttributes.addFlashAttribute("error", "You cannot change your own role");
                return "redirect:/admin/users";
            }

            // Validate new role
            if (!ROLES.contains(newRole)) {
                redirectAttributes.addFlashAttribute("error", "Invalid role: " + newRole);
                return "redirect:/admin/users";
            }

            // Check if we're removing the last admin
            if ("ADMIN".equals(targetUser.getRole()) && !"ADMIN".equals(newRole)) {
                long adminCount = userRepository.findAll().stream()
                        .filter(user -> "ADMIN".equals(user.getRole()))
                        .count();
                if (adminCount <= 1) {
                    redirectAttributes.addFlashAttribute("error",
                            "Cannot remove the last admin user from the system");
                    return "redirect:/admin/users";
                }
            }

            // Update role
            String oldRole = targetUser.getRole();
            targetUser.setRole(newRole);
            userRepository.save(targetUser);
            if (!targetUser.isStaff()) {
                assignmentService.releaseTickets(targetUser);
            }

            redirectAttributes.addFlashAttribute("success",
                    "User '" + targetUser.getUsername() + "' role changed from " + oldRole + " to " + newRole + "!");

            System.out.println("Admin " + currentAdmin.getUsername() + " changed user " +
                    targetUser.getUsername() + " role from " + oldRole + " to " + newRole);

        } catch (Exception e) {
            System.err.println("Error updating user role: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Failed to update user role: " + e.getMessage());
        }

        return "redirect:/admin/users";
    }

    // Delete user
    @PostMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Long id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            if (authentication == null) {
                redirectAttributes.addFlashAttribute("error", "Authentication required");
                return "redirect:/login";
            }

            // Get current admin user
            User currentAdmin = userRepository.findByUsername(authentication.getName());
            if (currentAdmin == null) {
                redirectAttributes.addFlashAttribute("error", "Admin user not found");
                return "redirect:/admin/users";
            }

            // Find target user
            User targetUser = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));

            // Prevent self-deletion
            if (targetUser.getId().equals(currentAdmin.getId())) {
                redirectAttributes.addFlashAttribute("error", "You cannot delete your own account");
                return "redirect:/admin/users";
            }

            // Check if we're deleting the last admin
            if ("ADMIN".equals(targetUser.getRole())) {
                long adminCount = userRepository.findAll().stream()
                        .filter(user -> "ADMIN".equals(user.getRole()))
                        .count();
                if (adminCount <= 1) {
                    redirectAttributes.addFlashAttribute("error",
                            "Cannot delete the last admin user from the system");
                    return "redirect:/admin/users";
                }
            }

            // Store user info for success message
            String username = targetUser.getUsername();
            String role = targetUser.getRole();

            // Delete user
            accountService.deleteAccount(targetUser);

            redirectAttributes.addFlashAttribute("success",
                    "User '" + username + "' (" + role + ") deleted successfully!");

            System.out.println("Admin " + currentAdmin.getUsername() + " deleted user: " + username + " (" + role + ")");

        } catch (Exception e) {
            System.err.println("Error deleting user: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Failed to delete user: " + e.getMessage());
        }

        return "redirect:/admin/users";
    }


}