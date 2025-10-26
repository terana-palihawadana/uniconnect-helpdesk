package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.InternalNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InternalNoteRepository extends JpaRepository<InternalNote, Long> {

    // Fetch all internal notes for a ticket (chronological order)
    List<InternalNote> findByTicketOrderByCreatedAtAsc(Ticket ticket);

    // Fetch all internal notes for a ticket by a specific staff user
    List<InternalNote> findByTicketAndUserOrderByCreatedAtAsc(Ticket ticket, User user);

    // Count notes for a given ticket (for dashboard badge)
    long countByTicket(Ticket ticket);

    List<InternalNote> findByUser(User user);
}
