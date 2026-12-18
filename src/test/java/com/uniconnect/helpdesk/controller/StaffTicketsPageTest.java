package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.config.LoginAttempts;
import com.uniconnect.helpdesk.config.SecurityConfig;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.InternalNoteService;
import com.uniconnect.helpdesk.service.ReplyService;
import com.uniconnect.helpdesk.strategy.AssignmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AcademicDashboardController.class)
@Import({SecurityConfig.class, LoginAttempts.class})
class StaffTicketsPageTest {

    @Autowired private MockMvc mvc;

    @MockitoBean private TicketRepository ticketRepository;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private InternalNoteService internalNoteService;
    @MockitoBean private AssignmentService assignmentService;
    @MockitoBean private ReplyService replyService;

    private static Ticket ticket(long id, Ticket.TicketStatus status, User staff) {
        Ticket ticket = new Ticket();
        ticket.setId(id);
        ticket.setTicketId("TKT-" + id);
        ticket.setTitle("Title");
        ticket.setCategory(Ticket.TicketCategory.IT_SERVICES);
        ticket.setStatus(status);
        ticket.setSubmittedBy(staff);
        ticket.setAssignedTo(staff);
        return ticket;
    }

    @Test
    void queueShowsOnlyTheTeamsTicketsAndRemembersTheFilters() throws Exception {
        User staff = new User();
        staff.setId(1L);
        staff.setUsername("support");
        staff.setRole("SUPPORT");
        Ticket open = ticket(1, Ticket.TicketStatus.OPEN, staff);
        open.setCreatedAt(LocalDateTime.now());
        Ticket academic = ticket(2, Ticket.TicketStatus.OPEN, staff);
        academic.setCreatedAt(LocalDateTime.now());
        academic.setCategory(Ticket.TicketCategory.ACADEMIC);
        academic.setAssignedTo(null);
        when(userRepository.findByUsername("support")).thenReturn(staff);
        when(ticketRepository.findAll()).thenReturn(List.of(open, academic));

        // The tabs and dropdowns are drawn by tables.js, which keeps them for the session (data-remember)
        mvc.perform(get("/academic/dashboard").with(user("support").roles("SUPPORT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("TKT-1")))
                .andExpect(content().string(not(containsString("TKT-2"))))
                .andExpect(content().string(containsString("data-remember")));
    }

    @Test
    void assignedTicketsShowUnreadRepliesAndResolveOnlyWhenUnfinished() throws Exception {
        User staff = new User();
        staff.setId(1L);
        staff.setUsername("support");
        staff.setRole("SUPPORT");
        when(userRepository.findByUsername("support")).thenReturn(staff);
        when(ticketRepository.findByAssignedToOrderByCreatedAtDesc(staff)).thenReturn(List.of(
                ticket(1, Ticket.TicketStatus.IN_PROGRESS, staff), ticket(2, Ticket.TicketStatus.RESOLVED, staff)));
        when(replyService.countUnreadByTicket(staff)).thenReturn(Map.of(1L, 2L));

        mvc.perform(get("/academic/my-assigned-tickets").with(user("support").roles("SUPPORT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 new")))
                .andExpect(content().string(containsString("/academic/tickets/resolve/1")))
                .andExpect(content().string(not(containsString("/academic/tickets/resolve/2"))));
    }
}
