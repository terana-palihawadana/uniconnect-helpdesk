package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.InternalNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.InternalNoteRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InternalNoteService {

    private final InternalNoteRepository internalNoteRepository;

    public InternalNoteService(InternalNoteRepository internalNoteRepository) {
        this.internalNoteRepository = internalNoteRepository;
    }

    // Create Internal Note
    @Transactional
    public InternalNote createInternalNote(String content, Ticket ticket, User user) {
        InternalNote note = new InternalNote();
        note.setContent(FormText.required("Note", content, 2000));
        note.setTicket(ticket);
        note.setUser(user);
        note.setCreatedAt(LocalDateTime.now());
        note.setEdited(false);
        return internalNoteRepository.save(note);
    }

    // Get Internal notes for a ticket
    public List<InternalNote> getNotesForTicket(Ticket ticket) {
        return internalNoteRepository.findByTicketOrderByCreatedAtAsc(ticket);
    }

    // Get Single internal note by ID
    public InternalNote getNoteById(Long noteId) {
        return internalNoteRepository.findById(noteId)
                .orElseThrow(() -> new IllegalArgumentException("Internal note not found with id: " + noteId));
    }

    // Update Internal Note
    @Transactional
    public InternalNote updateInternalNote(Long noteId, String newContent, User actor) {
        InternalNote note = getNoteById(noteId);

        if (!note.canEdit(actor)) {
            throw new IllegalStateException("You cannot edit someone else's note.");
        }

        note.setContent(FormText.required("Note", newContent, 2000));
        note.setEdited(true);
        note.setUpdatedAt(LocalDateTime.now());

        return internalNoteRepository.save(note);
    }

    // Delete Internal Note
    @Transactional
    public void deleteInternalNote(Long noteId, User actor) {
        InternalNote note = getNoteById(noteId);

        if (!note.canDelete(actor)) {
            throw new IllegalStateException("You cannot delete someone else's note.");
        }

        internalNoteRepository.delete(note);
    }

    // Count Internal Note for badge / UI
    public long countNotesForTicket(Ticket ticket) {
        return internalNoteRepository.countByTicket(ticket);
    }
}
