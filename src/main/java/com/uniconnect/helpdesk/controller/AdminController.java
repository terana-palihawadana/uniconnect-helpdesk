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
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public AdminController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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

            if (password.length() < 6) {
                redirectAttributes.addFlashAttribute("error", "Password must be at least 6 characters long");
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