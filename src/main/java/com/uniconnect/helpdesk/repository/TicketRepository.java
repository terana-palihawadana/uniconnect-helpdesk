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

    // Tickets that own an uploaded file
    List<Ticket> findByAttachmentPath(String attachmentPath);

    // Tickets submitted by a specific user
    List<Ticket> findBySubmittedBy(User user);

    // Tickets assigned to a specific staff user
    List<Ticket> findByAssignedTo(User user);

    // Filter by category only
    List<Ticket> findByCategory(Ticket.TicketCategory category);

    // Filter by status only
    List<Ticket> findByStatus(Ticket.TicketStatus status);

    // Filter by priority only
    List<Ticket> findByPriority(Ticket.TicketPriority priority);

    // Filter by status + category
    List<Ticket> findByStatusAndCategory(Ticket.TicketStatus status, Ticket.TicketCategory category);

    // Filter by status + priority
    List<Ticket> findByStatusAndPriority(Ticket.TicketStatus status, Ticket.TicketPriority priority);

    // Filter by category + priority
    List<Ticket> findByCategoryAndPriority(Ticket.TicketCategory category, Ticket.TicketPriority priority);

    // Filter by status + category + priority
    List<Ticket> findByStatusAndCategoryAndPriority(
            Ticket.TicketStatus status,
            Ticket.TicketCategory category,
            Ticket.TicketPriority priority
    );


    // User-specific tickets ordered by date
    @Query("SELECT t FROM Ticket t WHERE t.submittedBy = :user ORDER BY t.createdAt DESC")
    List<Ticket> findUserTicketsOrderByDate(@Param("user") User user);

    // Count tickets for a user
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.submittedBy = :user")
    long countBySubmittedBy(@Param("user") User user);

    // Count tickets for a user with a specific status
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.submittedBy = :user AND t.status = :status")
    long countBySubmittedByAndStatus(@Param("user") User user, @Param("status") Ticket.TicketStatus status);

    // Dashboard stats
    long countByStatus(Ticket.TicketStatus status);

    // Find tickets by user and status
    List<Ticket> findBySubmittedByAndStatus(User submittedBy, Ticket.TicketStatus status);
}