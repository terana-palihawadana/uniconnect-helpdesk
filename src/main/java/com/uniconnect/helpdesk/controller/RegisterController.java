package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.PasswordRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RegisterController {

    private static final Logger logger = LoggerFactory.getLogger(RegisterController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("username", "");
        model.addAttribute("email", "");

        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam(defaultValue = "STUDENT") String role,
                           @RequestParam String email,
                           Model model) {

        // Only students register themselves; staff and admin accounts are created by an admin
        if (!"STUDENT".equals(role.trim())) {
            model.addAttribute("error", "Only student accounts can be registered here. Staff accounts are created by an administrator.");
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        // Validate required fields
        if (username == null || username.trim().isEmpty()) {
            model.addAttribute("error", "Username is required.");
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        String passwordProblem = PasswordRules.problem(password, username);
        if (passwordProblem != null) {
            model.addAttribute("error", passwordProblem);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        if (email == null || email.trim().isEmpty() || !email.contains("@")) {
            model.addAttribute("error", "Valid email address is required.");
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
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        // Check for duplicate email
        if (userRepository.findByEmail(email) != null) {
            model.addAttribute("error", "Email '" + email + "' is already registered. Please use a different email.");
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }

        try {
            // Create and save user
            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(password));
            user.setRole("STUDENT");
            user.setEmail(email);
            userRepository.save(user);

            return "redirect:/login?registered";

        } catch (Exception e) {
            // The details stay in the log; visitors only see a general message
            logger.error("Registration failed for '{}'", username, e);
            model.addAttribute("error", "Registration failed. Please try again.");
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            return "register";
        }
    }
}