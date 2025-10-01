package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.SystemNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.SystemNoteRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SystemNoteService {

    private final SystemNoteRepository systemNoteRepository;

    public SystemNoteService(SystemNoteRepository systemNoteRepository) {
        this.systemNoteRepository = systemNoteRepository;
    }

    // create system note
    @Transactional
    public SystemNote createSystemNote(Ticket ticket,
                                       Reply reply,
                                       String message,
                                       User actor,
                                       SystemNote.NoteType type) {
        SystemNote note = new SystemNote();
        note.setTicket(ticket);
        note.setReply(reply);  // can be null for ticket-level notes
        note.setTriggeredBy(actor);
        note.setContent(message);
        note.setType(type);
        note.setCreatedAt(LocalDateTime.now());

        return systemNoteRepository.save(note);
    }

    // save/update existing note
    @Transactional
    public SystemNote save(SystemNote note) {
        return systemNoteRepository.save(note);
    }

    // get all notes for a ticket
    public List<SystemNote> getNotesForTicket(Ticket ticket) {
        return systemNoteRepository.findByTicketOrderByCreatedAtAsc(ticket);
    }

    // get all notes for a reply
    public List<SystemNote> getNotesForReply(Ticket ticket, Long replyId) {
        return systemNoteRepository.findByTicketAndReply_IdOrderByCreatedAtAsc(ticket, replyId);
    }

    // get notes by type
    public List<SystemNote> getNotesByType(Ticket ticket, SystemNote.NoteType type) {
        return systemNoteRepository.findByTicketAndTypeOrderByCreatedAtAsc(ticket, type);
    }

    // get single note by ID
    public SystemNote getNoteById(Long id) {
        return systemNoteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("System note not found with id: " + id));
    }
}
