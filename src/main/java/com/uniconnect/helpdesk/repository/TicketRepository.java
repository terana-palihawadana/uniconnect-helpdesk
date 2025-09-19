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

    // ✅ FIXED: Add this method if missing
    List<Ticket> findBySubmittedBy(User user);

    List<Ticket> findByCategory(Ticket.TicketCategory category);
    List<Ticket> findByStatus(Ticket.TicketStatus status);

    @Query("SELECT t FROM Ticket t WHERE t.submittedBy = :user ORDER BY t.createdAt DESC")
    List<Ticket> findUserTicketsOrderByDate(@Param("user") User user);

    // ✅ FIXED: Add count methods if missing
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.submittedBy = :user")
    long countBySubmittedBy(@Param("user") User user);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.submittedBy = :user AND t.status = :status")
    long countBySubmittedByAndStatus(@Param("user") User user, @Param("status") Ticket.TicketStatus status);
}