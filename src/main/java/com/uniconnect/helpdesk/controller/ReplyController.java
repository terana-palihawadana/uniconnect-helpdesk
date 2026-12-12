package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.service.ReplyService;
import com.uniconnect.helpdesk.service.SystemNoteService;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping
public class ReplyController {

    private final ReplyService replyService;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final SystemNoteService systemNoteService;

    public ReplyController(ReplyService replyService,
                           TicketRepository ticketRepository,
                           UserRepository userRepository,
                           SystemNoteService systemNoteService) {
        this.replyService = replyService;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.systemNoteService = systemNoteService;
    }

    // Staff View Thread
    @GetMapping("/replies/ticket/{ticketId}")
    public String viewTicketThread(@PathVariable Long ticketId,
                                   @AuthenticationPrincipal UserDetails userDetails,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        try {
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));
            requireAccess(ticket, userRepository.findByUsername(userDetails.getUsername()));

            List<Object> timeline = buildTimeline(ticket);

            model.addAttribute("ticket", ticket);
            model.addAttribute("timeline", timeline);
            model.addAttribute("newReply", new Reply());

            return "ticket-replies"; // staff template
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/tickets/my-assigned-tickets";
        }
    }

    // Student View Thread
    @GetMapping("/student/replies/ticket/{ticketId}")
    public String viewStudentTicketThread(@PathVariable Long ticketId,
                                          @AuthenticationPrincipal UserDetails userDetails,
                                          Model model,
                                          RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            // Student can only view their own tickets
            if (!ticket.getSubmittedBy().getId().equals(currentUser.getId())) {
                redirectAttributes.addFlashAttribute("error", "You cannot view another student's ticket.");
                return "redirect:/student/my-tickets";
            }

            List<Object> timeline = buildTimeline(ticket);

            model.addAttribute("ticket", ticket);
            model.addAttribute("timeline", timeline);
            model.addAttribute("newReply", new Reply());

            return "ticket-replies-student-view"; // student template
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/student/my-tickets";
        }
    }

    // Add Reply
    @PostMapping("/replies/ticket/{ticketId}/add")
    public String addReply(@PathVariable Long ticketId,
                           @RequestParam String content,
                           @RequestParam(required = false) String subject,
                           @RequestParam(required = false) MultipartFile[] files,
                           @AuthenticationPrincipal UserDetails userDetails,
                           RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));
            requireAccess(ticket, currentUser);

            replyService.createReply(content, subject, ticket, currentUser, files);

            redirectAttributes.addFlashAttribute("success", "Reply added successfully!");

            // Redirect based on role (student vs staff)
            if (ticket.getSubmittedBy().getId().equals(currentUser.getId())) {
                return "redirect:/student/replies/ticket/" + ticketId;
            } else {
                return "redirect:/replies/ticket/" + ticketId;
            }

        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to add reply: " + e.getMessage());
            return "redirect:/student/replies/ticket/" + ticketId;
        }
    }

    // Edit Reply (Staff Only)
    @PostMapping("/replies/edit/{id}")
    public String editReply(@PathVariable("id") Long replyId,
                            @RequestParam String subject,
                            @RequestParam String content,
                            @AuthenticationPrincipal UserDetails userDetails,
                            RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            Reply updated = replyService.updateReply(replyId, subject, content, currentUser);

            redirectAttributes.addFlashAttribute("success", "Reply updated successfully!");
            return "redirect:/replies/ticket/" + updated.getTicket().getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to edit reply: " + e.getMessage());
            Long ticketId = replyService.getReplyById(replyId).getTicket().getId();
            return "redirect:/replies/ticket/" + ticketId;
        }
    }

    // Delete Reply(Staff Only)
    @PostMapping("/replies/delete/{id}")
    public String deleteReply(@PathVariable("id") Long replyId,
                              @AuthenticationPrincipal UserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        Long ticketId = null;
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            Reply reply = replyService.getReplyById(replyId);

            ticketId = reply.getTicket().getId();

            replyService.deleteReply(replyId, currentUser);
            redirectAttributes.addFlashAttribute("success", "Reply deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete reply: " + e.getMessage());
        }

        return (ticketId != null)
                ? "redirect:/replies/ticket/" + ticketId
                : "redirect:/tickets/my-assigned-tickets";
    }

    // Helper : students can only reach their own tickets
    private void requireAccess(Ticket ticket, User currentUser) {
        if (!ticket.canView(currentUser)) {
            throw new AccessDeniedException("You cannot access this ticket.");
        }
    }

    // Helper : Build Timeline
    private List<Object> buildTimeline(Ticket ticket) {
        List<Object> timeline = new ArrayList<>();
        timeline.add(ticket);
        timeline.addAll(replyService.getRepliesForTicket(ticket));
        timeline.addAll(systemNoteService.getNotesForTicket(ticket));

        timeline.sort(Comparator.comparing(item -> {
            if (item instanceof Ticket t) return t.getCreatedAt();
            if (item instanceof Reply r) return r.getCreatedAt();
            if (item instanceof SystemNote n) return n.getCreatedAt();
            return LocalDateTime.MIN;
        }));

        return timeline;
    }
}
