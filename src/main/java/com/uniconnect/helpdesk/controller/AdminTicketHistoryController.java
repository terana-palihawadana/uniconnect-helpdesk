package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.TicketHistory;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.service.TicketHistoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminTicketHistoryController {

    private final TicketRepository ticketRepository;
    private final TicketHistoryService ticketHistoryService;

    public AdminTicketHistoryController(TicketRepository ticketRepository,
                                        TicketHistoryService ticketHistoryService) {
        this.ticketRepository = ticketRepository;
        this.ticketHistoryService = ticketHistoryService;
    }

    // Admin-only ticket history view (read-only)
    @GetMapping("/history/ticket/{ticketId}")
    public String viewAdminTicketHistory(@PathVariable Long ticketId,
                                         Model model,
                                         RedirectAttributes redirectAttributes) {
        try {
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid ticket ID"));

            List<TicketHistory> history = ticketHistoryService.getHistoryForTicket(ticket);

            model.addAttribute("ticket", ticket);
            model.addAttribute("history", history);

            return "admin-ticket-history"; // admin-only template

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error loading ticket history: " + e.getMessage());
            return "redirect:/admin/tickets";
        }
    }
}