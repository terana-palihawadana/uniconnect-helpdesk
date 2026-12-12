package com.uniconnect.helpdesk.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    // Public landing page
    @GetMapping("/")
    public String landingPage() {
        return "home";
    }

    // Main role selection page
    @GetMapping("/login")
    public String roleSelection() {
        return "login";
    }

    // Student login page
    @GetMapping("/student/login")
    public String studentLogin() {
        return "student-login";
    }

    // Academic login page
    @GetMapping("/academic/login")
    public String academicLogin() {
        return "academic-login";
    }

    // Admin login page
    @GetMapping("/admin/login")
    public String adminLogin() {
        return "admin-login";
    }

    // Admin dashboard
    @GetMapping("/admin/home")
    public String adminHome() {
        return "admin-dashboard"; // Maps to your admin dashboard template
    }

    // Academic dashboard → redirect to /academic/dashboard (so AcademicDashboardController handles it)
    @GetMapping("/academic/home")
    public String academicHome() {
        return "redirect:/academic/dashboard"; // redirect instead of directly rendering
    }

    // Student dashboard redirect (handled by StudentDashboardController)
    @GetMapping("/student/home")
    public String studentHomeRedirect() {
        return "redirect:/student/dashboard";
    }

    // Legacy home redirect
    @GetMapping("/home")
    public String home() {
        return "redirect:/";
    }
}
