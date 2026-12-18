package com.uniconnect.helpdesk;

import com.uniconnect.helpdesk.entity.Feedback;
import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.FeedbackRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.InternalNoteService;
import com.uniconnect.helpdesk.service.ReplyService;
import com.uniconnect.helpdesk.service.SessionBookingService;
import com.uniconnect.helpdesk.service.TicketService;
import com.uniconnect.helpdesk.storage.FileStorage;
import com.uniconnect.helpdesk.strategy.AssignmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// What stays and what goes when an admin deletes an account. Runs the whole app on an in-memory database.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:deleted-account;MODE=MSSQLServer",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.admin.username=",
        "app.storage.bucket="
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DeletedAccountTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @MockitoBean private FileStorage fileStorage;
    @Autowired private SessionBookingService bookingService;
    @Autowired private TicketService ticketService;
    @Autowired private ReplyService replyService;
    @Autowired private InternalNoteService internalNoteService;
    @Autowired private AssignmentService assignmentService;

    private User student;
    private User lecturer;

    @BeforeEach
    void setUp() {
        account("admin", "ADMIN");
        student = account("student", "STUDENT");
        lecturer = account("lecturer", "ACADEMIC");
    }

    private User account(String name, String role) {
        User user = new User();
        user.setUsername(name);
        user.setEmail(name + "@example.com");
        user.setPassword("not used");
        user.setRole(role);
        return userRepository.save(user);
    }

    private void deleteLecturer() throws Exception {
        mvc.perform(post("/admin/users/delete/" + lecturer.getId()).with(csrf()).with(user("admin").roles("ADMIN")))
                .andExpect(flash().attributeExists("success"));
        assertFalse(userRepository.existsById(lecturer.getId()));
    }

    @Test
    void studentsCanStillOpenTheirConsultations() throws Exception {
        bookingService.createBooking(lecturer.getId(), "About the exam", student);
        deleteLecturer();

        mvc.perform(get("/student/book-sessions").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("About the exam")))
                .andExpect(content().string(containsString("Former staff member")));
    }

    @Test
    void requestsNobodyCanAnswerAreCancelled() throws Exception {
        Long waiting = bookingService.createBooking(lecturer.getId(), "Waiting", student).getId();
        Long rejected = bookingService.createBooking(lecturer.getId(), "Rejected", student).getId();
        bookingService.rejectBooking(rejected, lecturer);
        deleteLecturer();

        assertEquals(SessionBooking.BookingStatus.CANCELLED, bookingService.getBookingById(waiting).getStatus());
        assertEquals(SessionBooking.BookingStatus.REJECTED, bookingService.getBookingById(rejected).getStatus());
        mvc.perform(get("/student/book-sessions").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("status-cancelled"), containsString("Cancelled"))));
    }

    // A ticket the lecturer claimed and answered
    private Ticket answeredTicket() {
        Ticket form = new Ticket();
        form.setTitle("Exam date");
        form.setDescription("When is the exam?");
        form.setCategory(Ticket.TicketCategory.ACADEMIC);
        Ticket ticket = ticketService.createTicket(form, student,
                new MockMultipartFile("attachment", "timetable.pdf", "application/pdf", new byte[1]));
        assignmentService.assignTicket(ticket, lecturer, true);
        replyService.createReply("The exam is on Monday", null, ticket, lecturer, new MockMultipartFile[0]);
        internalNoteService.createInternalNote("Check the timetable first", ticket, lecturer);
        return ticket;
    }

    @Test
    void theHistoryKeepsTheirStepsWithoutTheirName() throws Exception {
        Ticket ticket = answeredTicket();
        mvc.perform(get("/admin/history/ticket/" + ticket.getId()).with(user("admin").roles("ADMIN")))
                .andExpect(content().string(containsString("By lecturer")));

        deleteLecturer();

        mvc.perform(get("/admin/history/ticket/" + ticket.getId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Ticket Assigned"),
                        containsString("By Former staff member"), not(containsString("By lecturer")))));
    }

    @Test
    void theirRepliesStayInTheConversation() throws Exception {
        Ticket ticket = answeredTicket();
        User colleague = account("colleague", "ACADEMIC");
        deleteLecturer();

        var showsTheReply = content().string(allOf(
                containsString("The exam is on Monday"), containsString("Former staff member"),
                containsString("lecturer is now handling this ticket"), not(containsString("Edited"))));
        mvc.perform(get("/admin/conversation/ticket/" + ticket.getId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(showsTheReply);
        mvc.perform(get("/replies/ticket/" + ticket.getId()).with(user(colleague.getUsername()).roles("ACADEMIC")))
                .andExpect(status().isOk()).andExpect(showsTheReply);

        // Still counted as unread until the student opens the conversation
        assertEquals(Map.of(ticket.getId(), 1L), replyService.countUnreadByTicket(student));
        mvc.perform(get("/student/replies/ticket/" + ticket.getId()).with(user("student").roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(showsTheReply);
        assertEquals(Map.of(), replyService.countUnreadByTicket(student));
    }

    @Test
    void theNextStaffMemberStillSeesTheirInternalNotes() throws Exception {
        Ticket ticket = answeredTicket();
        User colleague = account("colleague", "ACADEMIC");
        deleteLecturer();
        assignmentService.assignTicket(ticketRepository.findById(ticket.getId()).orElseThrow(), colleague, true);

        mvc.perform(get("/internal-notes/ticket/" + ticket.getId()).with(user("colleague").roles("ACADEMIC")))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Check the timetable first"), containsString("Former staff member"),
                        not(containsString("Edited:")))));
    }

    @Test
    void theStudentsAccountAndTicketCanStillBeDeletedAfterwards() throws Exception {
        answeredTicket();
        deleteLecturer();

        mvc.perform(post("/admin/users/delete/" + student.getId()).with(csrf()).with(user("admin").roles("ADMIN")))
                .andExpect(flash().attributeExists("success"));
        assertEquals(List.of(), ticketRepository.findAll());
    }

    @Test
    void aStudentsTicketsFeedbackNotesAndFilesGoWithTheAccount() throws Exception {
        Ticket ticket = answeredTicket();
        ticketService.addPersonalNote("Ask again on Friday", ticket, student);
        Feedback feedback = new Feedback();
        feedback.setTicket(ticket);
        feedback.setStudent(student);
        feedback.setRating(5);
        feedbackRepository.save(feedback);

        mvc.perform(post("/admin/users/delete/" + student.getId()).with(csrf()).with(user("admin").roles("ADMIN")))
                .andExpect(flash().attributeExists("success"));

        assertFalse(userRepository.existsById(student.getId()));
        assertTrue(userRepository.existsById(lecturer.getId()));
        assertEquals(List.of(), ticketRepository.findAll());
        assertEquals(List.of(), feedbackRepository.findAll());
        verify(fileStorage).delete(ticket.getAttachmentPath());
    }
}
