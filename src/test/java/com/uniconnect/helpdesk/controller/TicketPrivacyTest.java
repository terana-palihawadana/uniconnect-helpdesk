package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.config.LoginAttempts;
import com.uniconnect.helpdesk.config.SecurityConfig;
import com.uniconnect.helpdesk.entity.Attachment;
import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.AttachmentRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.ReplyService;
import com.uniconnect.helpdesk.service.SystemNoteService;
import com.uniconnect.helpdesk.service.TicketHistoryService;
import com.uniconnect.helpdesk.service.TicketService;
import com.uniconnect.helpdesk.storage.FileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AttachmentController.class, FileController.class, ReplyController.class, TicketController.class})
@Import({SecurityConfig.class, LoginAttempts.class})
class TicketPrivacyTest {

    @Autowired private MockMvc mvc;

    @MockitoBean private AttachmentRepository attachmentRepository;
    @MockitoBean private TicketRepository ticketRepository;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private ReplyService replyService;
    @MockitoBean private SystemNoteService systemNoteService;
    @MockitoBean private TicketHistoryService ticketHistoryService;
    @MockitoBean private TicketService ticketService;

    @MockitoBean private FileStorage fileStorage;

    private Ticket ticket;

    @BeforeEach
    void setUp() throws Exception {
        User owner = account(1, "owner", "STUDENT");
        account(2, "stranger", "STUDENT");
        User assigned = account(3, "assigned", "ACADEMIC");
        account(4, "colleague", "ACADEMIC");
        account(5, "admin", "ADMIN");
        account(6, "support", "SUPPORT");

        ticket = new Ticket();
        ticket.setId(10L);
        ticket.setTitle("Title");
        ticket.setCategory(Ticket.TicketCategory.ACADEMIC);
        ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
        ticket.setSubmittedBy(owner);
        ticket.setAssignedTo(assigned);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.findByAttachmentPath("attachment_1.pdf")).thenReturn(List.of(ticket));

        when(fileStorage.load(any())).thenReturn(Optional.of(new ByteArrayResource("data".getBytes())));

        Reply reply = new Reply();
        reply.setTicket(ticket);
        Attachment attachment = new Attachment();
        attachment.setFileName("notes.pdf");
        attachment.setFilePath("replies/notes.pdf");
        attachment.setReply(reply);
        when(attachmentRepository.findById(20L)).thenReturn(Optional.of(attachment));
    }

    private User account(long id, String name, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername(name);
        u.setRole(role);
        when(userRepository.findByUsername(name)).thenReturn(u);
        return u;
    }

    private static RequestPostProcessor as(String name, String role) {
        return user(name).roles(role);
    }

    private void expectReplyFile(String name, String role, int expected) throws Exception {
        mvc.perform(get("/attachments/reply/20").with(as(name, role))).andExpect(status().is(expected));
        mvc.perform(get("/attachments/download/20").with(as(name, role))).andExpect(status().is(expected));
    }

    @Test
    void deletePageShowsTheTicketAndTheLogoutButton() throws Exception {
        ticket.setTicketId("TKT-1");
        ticket.setCategory(Ticket.TicketCategory.IT_SERVICES);
        ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
        when(ticketService.getTicketById(eq(10L), any())).thenReturn(ticket);

        mvc.perform(get("/tickets/delete/10").with(as("owner", "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("TKT-1")))
                .andExpect(content().string(containsString("In progress")))
                .andExpect(content().string(containsString("action=\"/logout\" method=\"post\"")));
    }

    @Test
    void replyFilesOpenForTheOwnerStaffAndAdminsOnly() throws Exception {
        expectReplyFile("owner", "STUDENT", 200);
        expectReplyFile("assigned", "ACADEMIC", 200);
        expectReplyFile("admin", "ADMIN", 200);
        expectReplyFile("colleague", "ACADEMIC", 200);
        expectReplyFile("support", "SUPPORT", 403);
        expectReplyFile("stranger", "STUDENT", 403);
    }

    @Test
    void ticketFilesAreBlockedForOtherStudents() throws Exception {
        mvc.perform(get("/uploads/attachment_1.pdf").with(as("stranger", "STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/uploads/unknown.pdf").with(as("admin", "ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(get("/uploads/attachment_1.pdf").with(as("owner", "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string("data"));
    }

    @Test
    void aFileMissingFromStorageIsNotFound() throws Exception {
        when(fileStorage.load(any())).thenReturn(Optional.empty());
        expectReplyFile("owner", "STUDENT", 404);
        mvc.perform(get("/uploads/attachment_1.pdf").with(as("owner", "STUDENT"))).andExpect(status().isNotFound());
    }

    @Test
    void studentsCannotReachAnotherStudentsConversationOrHistory() throws Exception {
        mvc.perform(get("/replies/ticket/10").with(as("stranger", "STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/tickets/history/10").with(as("stranger", "STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(post("/replies/ticket/10/add").param("content", "hi").with(csrf()).with(as("stranger", "STUDENT")))
                .andExpect(status().isForbidden());
        verify(replyService, never()).createReply(any(), any(), any(), any(), any());
    }

    @Test
    void staffCanStillOpenConversationsAndHistory() throws Exception {
        mvc.perform(get("/replies/ticket/10").with(as("assigned", "ACADEMIC"))).andExpect(status().isOk());
        mvc.perform(get("/replies/ticket/10").with(as("colleague", "ACADEMIC"))).andExpect(status().isOk());
        mvc.perform(get("/tickets/history/10").with(as("colleague", "ACADEMIC"))).andExpect(status().isOk());
    }

    @Test
    void filesThatAreNotImagesOrPdfsAreDownloadedInsteadOfOpened() throws Exception {
        Attachment page = new Attachment();
        page.setFileName("page.html");
        page.setFilePath("replies/page.html");
        Reply reply = new Reply();
        reply.setTicket(ticket);
        page.setReply(reply);
        when(attachmentRepository.findById(21L)).thenReturn(Optional.of(page));

        mvc.perform(get("/attachments/reply/21").with(as("owner", "STUDENT")))
                .andExpect(header().string("Content-Disposition", startsWith("attachment")))
                .andExpect(content().contentType("application/octet-stream"));
        mvc.perform(get("/attachments/reply/20").with(as("owner", "STUDENT")))
                .andExpect(header().string("Content-Disposition", startsWith("inline")))
                .andExpect(content().contentType("application/pdf"));
    }

    @Test
    void rejectedFileShowsTheReasonOnTheRightPage() throws Exception {
        when(replyService.createReply(any(), any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Invalid file type"));
        mvc.perform(post("/replies/ticket/10/add").param("content", "hi").with(csrf()).with(as("assigned", "ACADEMIC")))
                .andExpect(redirectedUrl("/replies/ticket/10"));
        mvc.perform(post("/replies/ticket/10/add").param("content", "hi").with(csrf()).with(as("owner", "STUDENT")))
                .andExpect(redirectedUrl("/student/replies/ticket/10"));

        mvc.perform(get("/replies/ticket/10").flashAttr("error", "Invalid file type").with(as("assigned", "ACADEMIC")))
                .andExpect(content().string(containsString("Invalid file type")));
        mvc.perform(get("/student/replies/ticket/10").flashAttr("error", "Invalid file type").with(as("owner", "STUDENT")))
                .andExpect(content().string(containsString("Invalid file type")));
    }

    @Test
    void eachTeamOnlyOpensItsOwnTickets() throws Exception {
        mvc.perform(get("/replies/ticket/10").with(as("support", "SUPPORT"))).andExpect(status().isForbidden());

        ticket.setCategory(Ticket.TicketCategory.IT_SERVICES);
        mvc.perform(get("/replies/ticket/10").with(as("support", "SUPPORT"))).andExpect(status().isOk());
        mvc.perform(get("/replies/ticket/10").with(as("colleague", "ACADEMIC"))).andExpect(status().isForbidden());
        // Still assigned to this person, so they can finish it
        mvc.perform(get("/replies/ticket/10").with(as("assigned", "ACADEMIC"))).andExpect(status().isOk());
    }

    @Test
    void onlyTheStudentAndTheAssignedStaffMemberCanReply() throws Exception {
        mvc.perform(post("/replies/ticket/10/add").param("content", "hi").with(csrf()).with(as("colleague", "ACADEMIC")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/replies/ticket/10/add").param("content", "hi").with(csrf()).with(as("admin", "ADMIN")))
                .andExpect(status().isForbidden());
        verify(replyService, never()).createReply(any(), any(), any(), any(), any());
    }

    @Test
    void openingAConversationMarksItReadForTheTwoPeopleInIt() throws Exception {
        mvc.perform(get("/replies/ticket/10").with(as("colleague", "ACADEMIC")));
        verify(replyService, never()).markRead(any(), any());

        mvc.perform(get("/replies/ticket/10").with(as("assigned", "ACADEMIC")));
        mvc.perform(get("/student/replies/ticket/10").with(as("owner", "STUDENT")));
        verify(replyService, times(2)).markRead(eq(ticket), any());
    }

    @Test
    void ownerCanStillReply() throws Exception {
        mvc.perform(post("/replies/ticket/10/add").param("content", "hi").with(csrf()).with(as("owner", "STUDENT")))
                .andExpect(status().is3xxRedirection());
        verify(replyService).createReply(any(), any(), any(), any(), any());
    }
}
