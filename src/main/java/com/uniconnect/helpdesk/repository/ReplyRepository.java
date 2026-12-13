package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    // Mark what the other person wrote as read (no user means a former staff member)
    @Modifying
    @Query("UPDATE Reply r SET r.viewed = true WHERE r.ticket = :ticket AND (r.user IS NULL OR r.user <> :reader) AND r.viewed = false")
    void markRead(@Param("ticket") Ticket ticket, @Param("reader") User reader);

    // Unread replies per ticket for the person on either side of the conversation: [ticket id, count]
    @Query("SELECT t.id, COUNT(r) FROM Reply r JOIN r.ticket t WHERE r.viewed = false AND (r.user IS NULL OR r.user <> :reader) "
            + "AND (t.submittedBy = :reader OR t.assignedTo = :reader) GROUP BY t.id")
    List<Object[]> countUnread(@Param("reader") User reader);

    // Fetch recent replies within time window (e.g., for cleanup or notifications)
    List<Reply> findByCreatedAtAfter(LocalDateTime since);



}
