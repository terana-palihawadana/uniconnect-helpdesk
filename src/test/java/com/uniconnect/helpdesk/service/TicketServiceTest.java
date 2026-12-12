package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepository ticketRepository;
    @InjectMocks private TicketService ticketService;

    @Test
    void newTicketIgnoresFieldsThatAreNotOnTheForm() throws Exception {
        when(ticketRepository.save(any())).thenAnswer(call -> call.getArgument(0));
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

        assertNull(saved.getId());
        assertNull(saved.getAttachmentPath());
        assertNull(saved.getAssignedTo());
        assertSame(student, saved.getSubmittedBy());
        assertEquals("Wifi", saved.getTitle());
        assertEquals("No signal", saved.getDescription());
        assertEquals(Ticket.TicketCategory.IT_SERVICES, saved.getCategory());
        assertEquals(Ticket.TicketPriority.HIGH, saved.getPriority());
    }
}
