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

    // Resolved tickets waiting to be closed
    List<Ticket> findByStatusAndResolvedAtBefore(Ticket.TicketStatus status, java.time.LocalDateTime time);

    // Resolved tickets saved before resolvedAt existed
    List<Ticket> findByStatusAndResolvedAtIsNull(Ticket.TicketStatus status);

    // Finished tickets of one student, for feedback
    List<Ticket> findBySubmittedByAndStatusIn(User submittedBy, List<Ticket.TicketStatus> statuses);

    long countByStatus(Ticket.TicketStatus status);

    // A staff member's queue: the types of ticket their team handles, plus any assigned to them, newest first
    @Query("SELECT t FROM Ticket t WHERE t.category IN :categories OR t.assignedTo = :staff ORDER BY t.createdAt DESC")
    List<Ticket> findQueue(@Param("categories") List<Ticket.TicketCategory> categories, @Param("staff") User staff);

    // Open tickets nobody has claimed since before the given time
    List<Ticket> findByStatusAndAssignedToIsNullAndCreatedAtBefore(Ticket.TicketStatus status, java.time.LocalDateTime time);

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

}