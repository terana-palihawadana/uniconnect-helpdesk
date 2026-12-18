package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.Ticket.TicketStatus;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.SessionBookingRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.ReplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
@RequestMapping("/student")
public class StudentDashboardController {

    /** Number of ticket cards on the dashboard. */
    private static final int RECENT_TICKETS = 3;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private SessionBookingRepository sessionBookingRepository;

    @Autowired
    private ReplyService replyService;

    @GetMapping("/dashboard")
    public String studentDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userDetails == null ? null : userRepository.findByUsername(userDetails.getUsername());
        if (user == null) {
            return "redirect:/login?role=STUDENT";
        }

        // Newest first
        List<Ticket> tickets = ticketRepository.findUserTicketsOrderByDate(user);
        Map<Long, Long> unread = replyService.countUnreadByTicket(user);

        // Consultations still to come: requests waiting for an answer, and accepted ones not yet held
        LocalDateTime now = LocalDateTime.now();
        List<SessionBooking> bookings = sessionBookingRepository.findByStudentOrderByRequestedAtDesc(user);
        List<SessionBooking> accepted = bookings.stream()
                .filter(b -> b.getStatus() == SessionBooking.BookingStatus.ACCEPTED
                        && (b.getAssignedStartTime() == null || b.getAssignedStartTime().isAfter(now)))
                .toList();
        long pendingSessions = bookings.stream()
                .filter(b -> b.getStatus() == SessionBooking.BookingStatus.PENDING)
                .count();
        LocalDateTime nextSession = accepted.stream()
                .map(SessionBooking::getAssignedStartTime)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(null);

        model.addAttribute("username", user.getUsername());
        model.addAttribute("totalTickets", tickets.size());
        model.addAttribute("openTickets", countStatus(tickets, TicketStatus.OPEN));
        model.addAttribute("inProgressTickets", countStatus(tickets, TicketStatus.IN_PROGRESS));
        model.addAttribute("resolvedTickets", tickets.stream().filter(Ticket::isFinished).count());
        model.addAttribute("upcomingSessions", accepted.size() + pendingSessions);
        model.addAttribute("pendingSessions", pendingSessions);
        model.addAttribute("nextSession", nextSession);
        model.addAttribute("unread", unread);
        model.addAttribute("unreadTotal", unread.values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("recentTickets", tickets.stream().limit(RECENT_TICKETS).toList());
        return "student-dashboard";
    }

    private static long countStatus(List<Ticket> tickets, TicketStatus status) {
        return tickets.stream().filter(t -> t.getStatus() == status).count();
    }
}
