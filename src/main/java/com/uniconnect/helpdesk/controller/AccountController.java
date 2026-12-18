package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.PasswordRules;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

// The signed-in person's own account: for now, changing the password
@Controller
public class AccountController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/account/password")
    public String passwordForm() {
        return "account-password";
    }

    @PostMapping("/account/password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 Authentication authentication,
                                 Model model) {
        User user = userRepository.findByUsername(authentication.getName());
        String problem;
        if (user == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            problem = "Your current password is not correct.";
        } else if (!newPassword.equals(confirmPassword)) {
            problem = "The two new passwords are not the same.";
        } else if (newPassword.equals(currentPassword)) {
            problem = "The new password must be different from the current one.";
        } else {
            problem = PasswordRules.problem(newPassword, user.getUsername());
        }

        if (problem != null) {
            model.addAttribute("error", problem);
            return "account-password";
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return "redirect:/account/password?changed";
    }
}
