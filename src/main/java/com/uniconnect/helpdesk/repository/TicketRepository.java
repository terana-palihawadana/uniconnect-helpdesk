package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Ticket findByTicketId(String ticketId);

    // Tickets still using an older number format
    List<Ticket> findByTicketIdStartingWith(String prefix);

    // Tickets that own an uploaded file
    List<Ticket> findByAttachmentPath(String attachmentPath);

    // Tickets submitted by a specific user
    List<Ticket> findBySubmittedBy(User user);

    // Tickets assigned to a specific staff user
    List<Ticket> findByAssignedTo(User user);

    // The same tickets, newest first
    List<Ticket> findByAssignedToOrderByCreatedAtDesc(User user);

    // User-specific tickets ordered by date
    @Query("SELECT t FROM Ticket t WHERE t.submittedBy = :user ORDER BY t.createdAt DESC")
    List<Ticket> findUserTicketsOrderByDate(@Param("user") User user);

    // Count tickets for a user
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.submittedBy = :user")
    long countBySubmittedBy(@Param("user") User user);

    // Count tickets for a user with a specific status
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.submittedBy = :user AND t.status = :status")
    long countBySubmittedByAndStatus(@Param("user") User user, @Param("status") Ticket.TicketStatus status);

    // Find tickets by user and status
    List<Ticket> findBySubmittedByAndStatus(User submittedBy, Ticket.TicketStatus status);

}