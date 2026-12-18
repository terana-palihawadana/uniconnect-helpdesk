package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.TicketHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {

    // Fetch all history entries for a ticket, ordered by createdAt ascending
    List<TicketHistory> findByTicketOrderByCreatedAtAsc(Ticket ticket);

    // Latest activity across all tickets
    List<TicketHistory> findTop10ByOrderByCreatedAtDesc();

    // Entries that only name the person, from before history was linked to accounts
    List<TicketHistory> findByUserIsNullAndPerformedByNotIn(List<String> names);
}
