package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RegisterController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/register")
    public String registerForm(@RequestParam(required = false) String role, Model model) {
        // ✅ FIXED: Proper role validation and default handling
        String selectedRole = "STUDENT"; // Default role

        if (role != null) {
            // Clean the role parameter (remove any encoding issues)
            role = role.trim();
            if ("ACADEMIC".equals(role) || "ADMIN".equals(role)) {
                selectedRole = role;
            }
        }

        model.addAttribute("selectedRole", selectedRole);
        model.addAttribute("username", "");
        model.addAttribute("email", "");

        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String role,
                           @RequestParam String email,
                           Model model) {

        // ✅ FIXED: Clean role parameter
        if (role != null) {
            role = role.trim();
        }

        // Validate role
        if (!"STUDENT".equals(role) && !"ACADEMIC".equals(role) && !"ADMIN".equals(role)) {
            model.addAttribute("error", "Invalid role selected. Please choose a valid role.");
            model.addAttribute("selectedRole", "STUDENT");
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        // Validate required fields
        if (username == null || username.trim().isEmpty()) {
            model.addAttribute("error", "Username is required.");
            model.addAttribute("selectedRole", role);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        if (password == null || password.length() < 6) {
            model.addAttribute("error", "Password must be at least 6 characters long.");
            model.addAttribute("selectedRole", role);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        if (email == null || email.trim().isEmpty() || !email.contains("@")) {
            model.addAttribute("error", "Valid email address is required.");
            model.addAttribute("selectedRole", role);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        // Clean inputs
        username = username.trim();
        email = email.trim();

        // Check for duplicate username
        if (userRepository.findByUsername(username) != null) {
            model.addAttribute("error", "Username '" + username + "' already exists. Please choose a different username.");
            model.addAttribute("selectedRole", role);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        // Check for duplicate email
        if (userRepository.findByEmail(email) != null) {
            model.addAttribute("error", "Email '" + email + "' is already registered. Please use a different email.");
            model.addAttribute("selectedRole", role);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        try {
            // Create and save user
            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(password));
            user.setRole(role);
            user.setEmail(email);
            userRepository.save(user);

            // Success - redirect to appropriate login page
            if ("ACADEMIC".equals(role)) {
                return "redirect:/academic/login?registered";
            } else if ("ADMIN".equals(role)) {
                return "redirect:/admin/login?registered";
            } else {
                return "redirect:/student/login?registered";
            }

        } catch (Exception e) {
            model.addAttribute("error", "Registration failed. Please try again. Error: " + e.getMessage());
            model.addAttribute("selectedRole", role);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }
    }
}