package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Feedback;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.FeedbackRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.FormText;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/student")
public class StudentFeedbackController {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/feedback")
    public String feedbackPage(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User student = userRepository.findByUsername(userDetails.getUsername());
        if (student == null) {
            return "redirect:/login";
        }

        List<Ticket> resolvedTickets = ticketRepository.findBySubmittedByAndStatusIn(student,
                List.of(Ticket.TicketStatus.RESOLVED, Ticket.TicketStatus.CLOSED));

        // Associate feedback with each ticket
        for (Ticket ticket : resolvedTickets) {
            Optional<Feedback> feedback = feedbackRepository.findByTicket(ticket);
            ticket.setFeedback(feedback.orElse(null));
        }

        model.addAttribute("resolvedTickets", resolvedTickets);

        return "student-feedback";
    }

    @PostMapping("/feedback/submit/{ticketId}")
    public String submitFeedback(@PathVariable Long ticketId,
                                 @RequestParam(required = false) Integer rating,
                                 @RequestParam(required = false) String comment,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketRepository.findById(ticketId).orElseThrow();

            if (!ticket.getSubmittedBy().getId().equals(student.getId()) || !ticket.isFinished()) {
                redirectAttributes.addFlashAttribute("error", "Invalid ticket");
                return "redirect:/student/feedback";
            }

            if (feedbackRepository.findByTicket(ticket).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Feedback already submitted");
                return "redirect:/student/feedback";
            }

            if (rating == null || rating < 1 || rating > 5) {
                redirectAttributes.addFlashAttribute("error", "Please select a valid rating (1-5 stars)");
                return "redirect:/student/feedback";
            }

            Feedback feedback = new Feedback();
            feedback.setTicket(ticket);
            feedback.setStudent(student);
            feedback.setRating(rating);
            feedback.setComment(FormText.optional("Comment", comment, 1000));
            feedbackRepository.save(feedback);

            redirectAttributes.addFlashAttribute("success", "Feedback submitted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to submit feedback: " + e.getMessage());
        }
        return "redirect:/student/feedback";
    }

    @PostMapping("/feedback/update/{feedbackId}")
    public String updateFeedback(@PathVariable Long feedbackId,
                                 @RequestParam(required = false) Integer rating,
                                 @RequestParam(required = false) String comment,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUsername(userDetails.getUsername());
            Feedback feedback = feedbackRepository.findById(feedbackId).orElseThrow();

            if (!feedback.getStudent().getId().equals(student.getId())) {
                redirectAttributes.addFlashAttribute("error", "Not your feedback");
                return "redirect:/student/feedback";
            }

            if (rating == null || rating < 1 || rating > 5) {
                redirectAttributes.addFlashAttribute("error", "Please select a valid rating (1-5 stars)");
                return "redirect:/student/feedback";
            }

            feedback.setRating(rating);
            feedback.setComment(FormText.optional("Comment", comment, 1000));
            feedbackRepository.save(feedback);

            redirectAttributes.addFlashAttribute("success", "Feedback updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update feedback: " + e.getMessage());
        }
        return "redirect:/student/feedback";
    }

    @PostMapping("/feedback/delete/{feedbackId}")
    public String deleteFeedback(@PathVariable Long feedbackId,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUsername(userDetails.getUsername());
            Feedback feedback = feedbackRepository.findById(feedbackId).orElseThrow();

            if (!feedback.getStudent().getId().equals(student.getId())) {
                redirectAttributes.addFlashAttribute("error", "Not your feedback");
                return "redirect:/student/feedback";
            }

            feedbackRepository.delete(feedback);
            redirectAttributes.addFlashAttribute("success", "Feedback deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete feedback: " + e.getMessage());
        }
        return "redirect:/student/feedback";
    }
}