package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.SessionBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/academic")
public class AcademicSessionController {

    @Autowired
    private SessionBookingService bookingService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/sessions")
    public String sessionManagement(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User academic = userRepository.findByUsername(userDetails.getUsername());
        List<SessionBooking> pending = bookingService.getAcademicPendingBookings(academic);
        List<SessionBooking> all = bookingService.getAcademicBookings(academic);

        model.addAttribute("pendingBookings", pending);
        model.addAttribute("allBookings", all);
        return "academic/sessions";
    }

    @PostMapping("/sessions/accept/{id}")
    public String acceptBooking(@PathVariable Long id,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            User academic = userRepository.findByUsername(userDetails.getUsername());
            bookingService.acceptBooking(id, startTime, academic);
            redirectAttributes.addFlashAttribute("success", "Booking accepted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to accept booking: " + e.getMessage());
        }
        return "redirect:/academic/sessions";
    }

    @PostMapping("/sessions/reject/{id}")
    public String rejectBooking(@PathVariable Long id,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            User academic = userRepository.findByUsername(userDetails.getUsername());
            bookingService.rejectBooking(id, academic);
            redirectAttributes.addFlashAttribute("success", "Booking rejected.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to reject booking: " + e.getMessage());
        }
        return "redirect:/academic/sessions";
    }
}