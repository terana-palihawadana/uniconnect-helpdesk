package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.InternalNote;
import com.uniconnect.helpdesk.entity.PersonalNote;
import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.FeedbackRepository;
import com.uniconnect.helpdesk.repository.InternalNoteRepository;
import com.uniconnect.helpdesk.repository.PersonalNoteRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import jakarta.persistence.ManyToOne;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private InternalNoteRepository internalNoteRepository;
    @Mock private PersonalNoteRepository personalNoteRepository;
    @Mock private FeedbackRepository feedbackRepository;
    @InjectMocks private TicketService ticketService;

    @Test
    void deletingATicketRemovesItsNotesFirst() {
        User student = new User();
        student.setId(1L);
        Ticket ticket = new Ticket();
        ticket.setSubmittedBy(student);
        List<InternalNote> staffNotes = List.of(new InternalNote());
        List<PersonalNote> studentNotes = List.of(new PersonalNote());
        when(ticketRepository.findById(5L)).thenReturn(Optional.of(ticket));
        when(internalNoteRepository.findByTicketOrderByCreatedAtAsc(ticket)).thenReturn(staffNotes);
        when(personalNoteRepository.findByTicket(ticket)).thenReturn(studentNotes);
        when(feedbackRepository.findByTicket(ticket)).thenReturn(Optional.empty());

        ticketService.deleteTicket(5L, student);

        var order = inOrder(internalNoteRepository, personalNoteRepository, ticketRepository);
        order.verify(internalNoteRepository).deleteAll(staffNotes);
        order.verify(personalNoteRepository).deleteAll(studentNotes);
        order.verify(ticketRepository).delete(ticket);
    }

    @Test
    void deletingASessionBookingKeepsTheStudentAccount() throws Exception {
        ManyToOne student = SessionBooking.class.getDeclaredField("student").getAnnotation(ManyToOne.class);
        assertEquals(0, student.cascade().length);
    }

    @Test
    void blankOrTooLongTicketsAreNotSaved() {
        Ticket form = new Ticket();
        form.setTitle("   ");
        form.setDescription("No signal");
        form.setCategory(Ticket.TicketCategory.IT_SERVICES);
        assertThrows(IllegalArgumentException.class, () -> ticketService.createTicket(form, new User(), null));

        form.setTitle("Wifi");
        form.setDescription("x".repeat(1001));
        assertThrows(IllegalArgumentException.class, () -> ticketService.createTicket(form, new User(), null));
        verifyNoInteractions(ticketRepository);
    }

    @Test
    void aTicketCanOnlyBeEditedUntilStaffPickItUp() {
        User student = new User();
        student.setId(1L);
        Ticket ticket = new Ticket();
        ticket.setSubmittedBy(student);
        ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
        ticket.setAssignedTo(new User());
        when(ticketRepository.findById(5L)).thenReturn(Optional.of(ticket));
        Ticket form = new Ticket();
        form.setTitle("Changed");
        form.setDescription("Changed");
        form.setCategory(Ticket.TicketCategory.ACADEMIC);

        assertThrows(IllegalStateException.class, () -> ticketService.updateTicket(5L, form, null, student));
        assertNull(ticket.getTitle());

        ticket.setStatus(Ticket.TicketStatus.OPEN);
        ticket.setAssignedTo(null);
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        ticketService.updateTicket(5L, form, null, student);
        assertEquals("Changed", ticket.getTitle());
    }

    @Test
    void newTicketIgnoresFieldsThatAreNotOnTheForm() throws Exception {
        when(ticketRepository.save(any())).thenAnswer(call -> {
            Ticket ticket = call.getArgument(0);
            if (ticket.getId() == null) ticket.setId(42L);
            return ticket;
        });
        Ticket submitted = new Ticket();
        submitted.setId(99L);
        submitted.setAttachmentPath("attachment_of_someone_else.pdf");
        submitted.setAssignedTo(new User());
        submitted.setTitle("Wifi");
        submitted.setDescription("No signal");
        submitted.setCategory(Ticket.TicketCategory.IT_SERVICES);
        submitted.setPriority(Ticket.TicketPriority.HIGH);
        User student = new User();

        Ticket saved = ticketService.createTicket(submitted, student, null);

        assertEquals(42L, saved.getId());
        assertEquals("UC-" + saved.getCreatedAt().getYear() + "-0042", saved.getTicketId());
        assertNull(saved.getAttachmentPath());
        assertNull(saved.getAssignedTo());
        assertSame(student, saved.getSubmittedBy());
        assertEquals("Wifi", saved.getTitle());
        assertEquals("No signal", saved.getDescription());
        assertEquals(Ticket.TicketCategory.IT_SERVICES, saved.getCategory());
        assertEquals(Ticket.TicketPriority.HIGH, saved.getPriority());
    }
}
