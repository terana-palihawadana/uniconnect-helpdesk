package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReplyRepository extends JpaRepository<Reply, Long> {

    // Fetch replies by Ticket entity
    List<Reply> findByTicketOrderByCreatedAtAsc(Ticket ticket);

    // OR fetch directly by ticket.id if you want to use ticketId in controllers
    List<Reply> findByTicket_IdOrderByCreatedAtAsc(Long ticketId);

    // Fetch replies by ticket and user (to check ownership)
    List<Reply> findByTicket_IdAndUser_IdOrderByCreatedAtAsc(Long ticketId, Long userId);

    // Fetch unread replies for a ticket
    List<Reply> findByTicket_IdAndViewedFalse(Long ticketId);

    // Fetch recent replies within time window (e.g., for cleanup or notifications)
    List<Reply> findByCreatedAtAfter(LocalDateTime since);



}
