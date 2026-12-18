package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.config.Dashboards;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    // Public landing page
    @GetMapping("/")
    public String landingPage() {
        return "home";
    }

    // One sign-in page for every role; someone already signed in goes to their start page
    @GetMapping("/login")
    public String login(Authentication authentication) {
        return authentication == null ? "login" : "redirect:" + Dashboards.of(authentication);
    }

    // The old sign-in page for each role
    @GetMapping({"/student/login", "/academic/login", "/admin/login"})
    public String oldLoginPages() {
        return "redirect:/login";
    }

    // Start page for the signed-in role, used by the public pages
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        return "redirect:" + Dashboards.of(authentication);
    }

    @GetMapping("/academic/home")
    public String academicHome() {
        return "redirect:/academic/dashboard";
    }

    @GetMapping("/student/home")
    public String studentHomeRedirect() {
        return "redirect:/student/dashboard";
    }

    @GetMapping("/home")
    public String home() {
        return "redirect:/";
    }
}
