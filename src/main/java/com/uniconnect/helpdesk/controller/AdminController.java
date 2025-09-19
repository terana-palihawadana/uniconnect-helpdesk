package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder; // ✅ Field for constructor injection

    // ✅ FIXED: Constructor injection instead of field injection
    @Autowired
    public AdminController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Display all users
    @GetMapping("/users")
    public String manageUsers(Model model, Authentication authentication) {
        try {
            // Check if user is admin
            if (authentication == null || !authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                model.addAttribute("error", "Access denied. Administrator privileges required.");
                return "redirect:/login";
            }

            // Get all users
            List<User> users = userRepository.findAll();

            // Debug output
            System.out.println("=== Loading users for admin: " + authentication.getName() + " ===");
            System.out.println("Total users found: " + users.size());
            for (User user : users) {
                System.out.println("- " + user.getUsername() + " (" + user.getRole() + ") - " + user.getEmail());
            }
            System.out.println("===========================================");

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
                String searchTerm = keyword.trim().toLowerCase();
                // Simple search without streams
                List<User> allUsers = userRepository.findAll();
                users = allUsers.stream()
                        .filter(u -> u.getUsername().toLowerCase().contains(searchTerm) ||
                                u.getEmail().toLowerCase().contains(searchTerm) ||
                                u.getRole().toLowerCase().contains(searchTerm))
                        .collect(Collectors.toList());
                model.addAttribute("searchKeyword", keyword);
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
            model.addAttribute("error", "Search failed: " + e.getMessage());
            return "admin-users";
        }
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

            // Prevent self-deletion
            Long currentUserId = getCurrentUserId(authentication);
            if (currentUserId != null && currentUserId.equals(id)) {
                redirectAttributes.addFlashAttribute("error", "You cannot delete your own account!");
                return "redirect:/admin/users";
            }

            User user = userRepository.findById(id).orElse(null);
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found!");
                return "redirect:/admin/users";
            }

            // Delete user
            userRepository.delete(user);
            redirectAttributes.addFlashAttribute("success", "User '" + user.getUsername() + "' deleted successfully!");

            System.out.println("Admin " + authentication.getName() + " deleted user ID: " + id);

        } catch (Exception e) {
            System.err.println("Error deleting user: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Failed to delete user: " + e.getMessage());
        }

        return "redirect:/admin/users";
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

            User user = userRepository.findById(id).orElse(null);
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found!");
                return "redirect:/admin/users";
            }

            // Prevent self-modification
            Long currentUserId = getCurrentUserId(authentication);
            if (currentUserId != null && currentUserId.equals(id)) {
                redirectAttributes.addFlashAttribute("error", "You cannot change your own role!");
                return "redirect:/admin/users";
            }

            // Validate role
            if (!("STUDENT".equals(newRole) || "ACADEMIC".equals(newRole) || "ADMIN".equals(newRole))) {
                redirectAttributes.addFlashAttribute("error", "Invalid role selected!");
                return "redirect:/admin/users";
            }

            // Update role
            user.setRole(newRole);
            userRepository.save(user);

            redirectAttributes.addFlashAttribute("success",
                    "User '" + user.getUsername() + "' role updated to '" + newRole + "'!");

            System.out.println("Admin " + authentication.getName() +
                    " updated role of user " + user.getUsername() + " to " + newRole);

        } catch (Exception e) {
            System.err.println("Error updating role: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Failed to update role: " + e.getMessage());
        }

        return "redirect:/admin/users";
    }

    // Create new user
    @PostMapping("/users/create")
    public String createUser(@RequestParam String username,
                             @RequestParam String email,
                             @RequestParam String role,
                             @RequestParam(required = false) String password,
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

            if (role == null || !("STUDENT".equals(role) || "ACADEMIC".equals(role) || "ADMIN".equals(role))) {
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

            // Generate password if not provided
            String finalPassword;
            if (password == null || password.trim().isEmpty()) {
                finalPassword = "Temp" + System.currentTimeMillis() % 10000;
                redirectAttributes.addFlashAttribute("info",
                        "Temporary password generated: " + finalPassword);
            } else {
                finalPassword = password;
            }

            // Create and save user
            User newUser = new User();
            newUser.setUsername(username);
            newUser.setEmail(email);
            newUser.setRole(role);
            newUser.setPassword(passwordEncoder.encode(finalPassword)); // ✅ Uses injected passwordEncoder

            userRepository.save(newUser);

            redirectAttributes.addFlashAttribute("success",
                    "User '" + username + "' created successfully with role '" + role + "'!");

            System.out.println("Admin " + authentication.getName() + " created user: " + username + " (" + role + ")");

        } catch (Exception e) {
            System.err.println("Error creating user: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Failed to create user: " + e.getMessage());
        }

        return "redirect:/admin/users";
    }

    // Helper method
    private Long getCurrentUserId(Authentication authentication) {
        if (authentication == null) return null;
        User currentUser = userRepository.findByUsername(authentication.getName());
        return currentUser != null ? currentUser.getId() : null;
    }
}