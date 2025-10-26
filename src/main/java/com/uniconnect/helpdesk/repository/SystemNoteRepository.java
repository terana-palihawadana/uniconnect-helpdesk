package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.Reply;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SystemNoteRepository extends JpaRepository<SystemNote, Long> {

    // Fetch all system notes for a ticket (chronological)
    List<SystemNote> findByTicketOrderByCreatedAtAsc(Ticket ticket);

    // Fetch notes for a ticket tied to a specific reply (e.g., edit/delete logs)
    List<SystemNote> findByTicketAndReply_IdOrderByCreatedAtAsc(Ticket ticket, Long replyId);

    // Fetch notes for a ticket by type (e.g., REPLY_DELETED, REPLY_EDITED, etc.)
    List<SystemNote> findByTicketAndTypeOrderByCreatedAtAsc(Ticket ticket, SystemNote.NoteType type);

    // Fetch the most recent note for a ticket
    SystemNote findTopByTicketOrderByCreatedAtDesc(Ticket ticket);

    // Fetch the most recent system note for a reply
    Optional<SystemNote> findTopByReplyOrderByCreatedAtDesc(Reply reply);
}
