package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.Attachment;
import com.uniconnect.helpdesk.entity.PersonalNote;
import com.uniconnect.helpdesk.entity.Reply;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.FeedbackRepository;
import com.uniconnect.helpdesk.repository.InternalNoteRepository;
import com.uniconnect.helpdesk.repository.PersonalNoteRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.storage.FileStorage;
import com.uniconnect.helpdesk.storage.StorageException;
import com.uniconnect.helpdesk.strategy.AssignmentContext;
import com.uniconnect.helpdesk.strategy.RoundRobinAssignment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TicketService {

    private static final Logger logger = LoggerFactory.getLogger(TicketService.class);

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private PersonalNoteRepository personalNoteRepository;

    @Autowired
    private InternalNoteRepository internalNoteRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoundRobinAssignment roundRobinAssignment;

    @Autowired
    private AssignmentContext assignmentContext;

    @Autowired
    private FileStorage fileStorage;

    public Ticket createTicket(Ticket submitted, User user, MultipartFile file) {
        // Copy only the form fields, so a request cannot set the id, owner or attachment path
        Ticket ticket = new Ticket();
        copyForm(submitted, ticket);

        // The readable number comes from the database id, so it is only known after the first save
        ticket.setTicketId("UC-NEW-" + UUID.randomUUID());

        ticket.setSubmittedBy(user);
        ticket.setCreatedAt(LocalDateTime.now());
        ticket.setStatus(Ticket.TicketStatus.OPEN);

        if (file != null && !file.isEmpty()) {
            ticket.setAttachmentPath(FileUploads.store(file, fileStorage, "attachment_"));
        }

        Ticket saved = ticketRepository.save(ticket);
        saved.setTicketId(Ticket.readableId(saved.getCreatedAt().getYear(), saved.getId()));
        return ticketRepository.save(saved);
    }

    public Ticket updateTicket(Long ticketId, Ticket updatedTicket, MultipartFile file, User user) {
        Ticket existingTicket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!existingTicket.getSubmittedBy().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to update this ticket");
        }

        boolean categoryChanged = existingTicket.getCategory() != updatedTicket.getCategory();
        copyForm(updatedTicket, existingTicket);
        // A ticket moved to another team goes back to the queue, so the right people pick it up
        if (categoryChanged && existingTicket.getStatus() == Ticket.TicketStatus.IN_PROGRESS
                && !existingTicket.isHandledBy(existingTicket.getAssignedTo())) {
            existingTicket.setAssignedTo(null);
            existingTicket.setStatus(Ticket.TicketStatus.OPEN);
        }
        existingTicket.setUpdatedAt(LocalDateTime.now());

        String replacedFile = null;
        if (file != null && !file.isEmpty()) {
            String fileName = FileUploads.store(file, fileStorage, "attachment_");
            replacedFile = existingTicket.getAttachmentPath();
            existingTicket.setAttachmentPath(fileName);
        }

        Ticket saved = ticketRepository.save(existingTicket);
        // The old file goes last, so a rejected upload or a failed save keeps it
        deleteFile(replacedFile);
        return saved;
    }

    private void copyForm(Ticket form, Ticket ticket) {
        String title = FormText.required("Title", form.getTitle(), 255);
        String description = FormText.required("Description", form.getDescription(), 1000);
        if (form.getCategory() == null) throw new IllegalArgumentException("Please select a category.");
        ticket.setTitle(title);
        ticket.setDescription(description);
        ticket.setCategory(form.getCategory());
        ticket.setPriority(form.getPriority() == null ? Ticket.TicketPriority.MEDIUM : form.getPriority());
    }

    public List<Ticket> getUserTickets(User user) {
        return ticketRepository.findUserTicketsOrderByDate(user);
    }

    public Ticket getTicketById(Long id, User user) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getSubmittedBy().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to view this ticket");
        }

        return ticket;
    }

    @Transactional
    public void deleteTicket(Long ticketId, User user) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getSubmittedBy().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to delete this ticket");
        }

        List<String> files = new ArrayList<>();
        files.add(ticket.getAttachmentPath());
        for (Reply reply : ticket.getReplies()) {
            for (Attachment attachment : reply.getAttachments()) {
                files.add(attachment.getFilePath());
            }
        }

        // Notes and feedback point at the ticket, so they have to go first
        internalNoteRepository.deleteAll(internalNoteRepository.findByTicketOrderByCreatedAtAsc(ticket));
        personalNoteRepository.deleteAll(personalNoteRepository.findByTicket(ticket));
        feedbackRepository.findByTicket(ticket).ifPresent(feedbackRepository::delete);
        ticketRepository.delete(ticket);
        ticketRepository.flush();

        // Remove the files only once the database has accepted the delete
        files.forEach(this::deleteFile);
    }

    // A file that cannot be deleted is only left over, so it does not stop the request
    private void deleteFile(String name) {
        if (name == null || name.isEmpty()) return;
        try {
            fileStorage.delete(name);
        } catch (StorageException e) {
            logger.warn("Could not delete file {}", name, e);
        }
    }

    public PersonalNote addPersonalNote(String noteText, Ticket ticket, User user) {
        if (noteText == null || noteText.trim().isEmpty()) {
            throw new RuntimeException("Note text is required");
        }
        if (noteText.length() > 500) {
            throw new RuntimeException("Note must be under 500 characters");
        }

        if (!ticket.getSubmittedBy().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to add note to this ticket");
        }

        PersonalNote note = new PersonalNote();
        note.setNoteText(noteText.trim());
        note.setCreatedAt(LocalDateTime.now());
        note.setTicket(ticket);
        note.setUser(user);

        return personalNoteRepository.save(note);
    }

    public List<PersonalNote> getPersonalNotesForTicket(Ticket ticket, User user) {
        return personalNoteRepository.findByTicketAndUser(ticket, user);
    }

    public PersonalNote updatePersonalNote(Long noteId, String noteText, User user) {
        PersonalNote note = personalNoteRepository.findById(noteId)
                .orElseThrow(() -> new RuntimeException("Personal note not found"));

        if (!note.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to update this note");
        }

        if (noteText == null || noteText.trim().isEmpty()) {
            throw new RuntimeException("Note text is required");
        }
        if (noteText.length() > 500) {
            throw new RuntimeException("Note must be under 500 characters");
        }

        note.setNoteText(noteText.trim());
        return personalNoteRepository.save(note);
    }

    public void deletePersonalNote(Long noteId, User user) {
        PersonalNote note = personalNoteRepository.findById(noteId)
                .orElseThrow(() -> new RuntimeException("Personal note not found"));

        if (!note.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to delete this note");
        }

        personalNoteRepository.delete(note);
    }


}
