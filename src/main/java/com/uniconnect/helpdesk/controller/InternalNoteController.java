package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.InternalNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.service.InternalNoteService;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/internal-notes")
public class InternalNoteController {

    @Autowired
    private InternalNoteService internalNoteService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    // ==================== View Notes for Ticket ====================
    @GetMapping("/ticket/{ticketId}")
    public String getNotes(@PathVariable Long ticketId,
                           @RequestParam(value = "edit", required = false) Long editNoteId,
                           @AuthenticationPrincipal UserDetails userDetails,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

        // Only assigned staff can access
        if (ticket.getAssignedTo() == null || !ticket.getAssignedTo().getId().equals(currentUser.getId())) {
            redirectAttributes.addFlashAttribute("error",
                    "You are not allowed to view internal notes for this ticket.");
            return "redirect:/academic/my-assigned-tickets";
        }

        List<InternalNote> notes = internalNoteService.getNotesForTicket(ticket);

        model.addAttribute("ticket", ticket);
        model.addAttribute("notes", notes);
        model.addAttribute("newNote", new InternalNote());
        model.addAttribute("editingNoteId", editNoteId); // ✅ pass editing note id

        return "internal-notes";
    }

    // ==================== Add Note ====================
    @PostMapping("/ticket/{ticketId}/add")
    public String addNote(@PathVariable Long ticketId,
                          @RequestParam String content,
                          @AuthenticationPrincipal UserDetails userDetails,
                          RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            if (ticket.getAssignedTo() == null || !ticket.getAssignedTo().getId().equals(currentUser.getId())) {
                redirectAttributes.addFlashAttribute("error", "You are not allowed to add notes.");
                return "redirect:/academic/my-assigned-tickets";
            }

            internalNoteService.createInternalNote(content, ticket, currentUser);
            redirectAttributes.addFlashAttribute("success", "Internal note added successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/internal-notes/ticket/" + ticketId;
    }

    // ==================== Edit Note ====================
    @PostMapping("/edit/{id}")
    public String editNote(@PathVariable Long id,
                           @RequestParam String content,
                           @AuthenticationPrincipal UserDetails userDetails,
                           RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            InternalNote note = internalNoteService.getNoteById(id);
            Ticket ticket = note.getTicket();

            if (ticket.getAssignedTo() == null || !ticket.getAssignedTo().getId().equals(currentUser.getId())) {
                redirectAttributes.addFlashAttribute("error", "You are not allowed to edit this note.");
                return "redirect:/academic/my-assigned-tickets";
            }

            internalNoteService.updateInternalNote(id, content, currentUser);
            redirectAttributes.addFlashAttribute("success", "Internal note updated successfully!");
            return "redirect:/internal-notes/ticket/" + ticket.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/academic/my-assigned-tickets";
        }
    }

    // ==================== Delete Note ====================
    @PostMapping("/delete/{id}")
    public String deleteNote(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        try {
            User currentUser = userRepository.findByUsername(userDetails.getUsername());
            InternalNote note = internalNoteService.getNoteById(id);
            Ticket ticket = note.getTicket();

            if (ticket.getAssignedTo() == null || !ticket.getAssignedTo().getId().equals(currentUser.getId())) {
                redirectAttributes.addFlashAttribute("error", "You are not allowed to delete this note.");
                return "redirect:/academic/my-assigned-tickets";
            }

            internalNoteService.deleteInternalNote(id, currentUser);
            redirectAttributes.addFlashAttribute("success", "Internal note deleted successfully!");
            return "redirect:/internal-notes/ticket/" + ticket.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/academic/my-assigned-tickets";
        }
    }
}
