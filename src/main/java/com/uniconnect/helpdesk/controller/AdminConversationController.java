package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.service.ReplyService;
import com.uniconnect.helpdesk.service.SystemNoteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminConversationController {

    private final ReplyService replyService;
    private final TicketRepository ticketRepository;
    private final SystemNoteService systemNoteService;

    public AdminConversationController(ReplyService replyService,
                                       TicketRepository ticketRepository,
                                       SystemNoteService systemNoteService) {
        this.replyService = replyService;
        this.ticketRepository = ticketRepository;
        this.systemNoteService = systemNoteService;
    }

    // Admin-only conversation view (read-only)
    @GetMapping("/conversation/ticket/{ticketId}")
    public String viewAdminConversation(@PathVariable Long ticketId,
                                        Model model,
                                        RedirectAttributes redirectAttributes) {
        try {
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            List<Object> timeline = buildTimeline(ticket);

            model.addAttribute("ticket", ticket);
            model.addAttribute("timeline", timeline);

            return "admin-conversation"; // admin-only template

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error loading conversation: " + e.getMessage());
            return "redirect:/admin/tickets";
        }
    }

    // Helper: Build Timeline (same logic as existing, but read-only)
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