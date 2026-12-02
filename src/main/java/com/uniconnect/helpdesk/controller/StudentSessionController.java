package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.SessionBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/student")
public class StudentSessionController {

    @Autowired
    private SessionBookingService bookingService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/book-sessions")
    public String bookSessions(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User student = userRepository.findByUsername(userDetails.getUsername());
        List<User> academics = userRepository.findByRole("ACADEMIC");
        List<SessionBooking> bookings = bookingService.getStudentBookings(student);

        model.addAttribute("academics", academics);
        model.addAttribute("bookings", bookings);
        return "student/book-sessions";
    }

    @PostMapping("/book-sessions/request")
    public String sendBookingRequest(@RequestParam Long academicId,
                                     @RequestParam String note,
                                     @AuthenticationPrincipal UserDetails userDetails,
                                     RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUsername(userDetails.getUsername());
            bookingService.createBooking(academicId, note, student);
            redirectAttributes.addFlashAttribute("success", "Booking request sent successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to send request: " + e.getMessage());
        }
        return "redirect:/student/book-sessions";
    }

    @PostMapping("/book-sessions/update-note/{id}")
    public String updateNote(@PathVariable Long id,
                             @RequestParam String note,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUsername(userDetails.getUsername());
            bookingService.updateNote(id, note, student);
            redirectAttributes.addFlashAttribute("success", "Note updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update note: " + e.getMessage());
        }
        return "redirect:/student/book-sessions";
    }

    @PostMapping("/book-sessions/delete/{id}")
    public String deleteBooking(@PathVariable Long id,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUsername(userDetails.getUsername());
            bookingService.deleteBooking(id, student);
            redirectAttributes.addFlashAttribute("success", "Booking request deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete request: " + e.getMessage());
        }
        return "redirect:/student/book-sessions";
    }
}