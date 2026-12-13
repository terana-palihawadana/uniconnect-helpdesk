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
import com.uniconnect.helpdesk.strategy.AssignmentContext;
import com.uniconnect.helpdesk.strategy.RoundRobinAssignment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TicketService {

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

    // Define upload directory
    private static final String UPLOAD_DIR = "uploads/";

    public Ticket createTicket(Ticket submitted, User user, MultipartFile file) throws IOException {
        // Copy only the form fields, so a request cannot set the id, owner or attachment path
        Ticket ticket = new Ticket();
        ticket.setTitle(submitted.getTitle());
        ticket.setDescription(submitted.getDescription());
        ticket.setCategory(submitted.getCategory());
        ticket.setPriority(submitted.getPriority());

        String ticketId = "TKT-" + System.currentTimeMillis() + "-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ticket.setTicketId(ticketId);

        ticket.setSubmittedBy(user);
        ticket.setCreatedAt(LocalDateTime.now());
        ticket.setStatus(Ticket.TicketStatus.OPEN);

        if (file != null && !file.isEmpty()) {
            String fileName = FileUploads.store(file, Paths.get(UPLOAD_DIR), "attachment_");
            ticket.setAttachmentPath(fileName);
        }

        return ticketRepository.save(ticket);
    }

    public Ticket updateTicket(Long ticketId, Ticket updatedTicket, MultipartFile file, User user) throws IOException {
        Ticket existingTicket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!existingTicket.getSubmittedBy().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized to update this ticket");
        }

        boolean categoryChanged = existingTicket.getCategory() != updatedTicket.getCategory();
        existingTicket.setTitle(updatedTicket.getTitle());
        existingTicket.setDescription(updatedTicket.getDescription());
        existingTicket.setCategory(updatedTicket.getCategory());
        existingTicket.setPriority(updatedTicket.getPriority());
        // A ticket moved to another team goes back to the queue, so the right people pick it up
        if (categoryChanged && existingTicket.getStatus() == Ticket.TicketStatus.IN_PROGRESS
                && !existingTicket.isHandledBy(existingTicket.getAssignedTo())) {
            existingTicket.setAssignedTo(null);
            existingTicket.setStatus(Ticket.TicketStatus.OPEN);
        }
        existingTicket.setUpdatedAt(LocalDateTime.now());

        if (file != null && !file.isEmpty()) {
            // Store the new file first, so a rejected upload keeps the old one
            String fileName = FileUploads.store(file, Paths.get(UPLOAD_DIR), "attachment_");
            if (existingTicket.getAttachmentPath() != null && !existingTicket.getAttachmentPath().isEmpty()) {
                try {
                    Path oldFilePath = Paths.get(UPLOAD_DIR).resolve(existingTicket.getAttachmentPath());
                    Files.deleteIfExists(oldFilePath);
                } catch (IOException e) {
                    System.err.println("Failed to delete old file: " + e.getMessage());
                }
            }
            existingTicket.setAttachmentPath(fileName);
        }

        return ticketRepository.save(existingTicket);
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

        List<Path> files = new ArrayList<>();
        if (ticket.getAttachmentPath() != null && !ticket.getAttachmentPath().isEmpty()) {
            files.add(Paths.get(UPLOAD_DIR).resolve(ticket.getAttachmentPath()));
        }
        for (Reply reply : ticket.getReplies()) {
            for (Attachment attachment : reply.getAttachments()) {
                files.add(Paths.get(attachment.getFilePath()));
            }
        }

        // Notes and feedback point at the ticket, so they have to go first
        internalNoteRepository.deleteAll(internalNoteRepository.findByTicketOrderByCreatedAtAsc(ticket));
        personalNoteRepository.deleteAll(personalNoteRepository.findByTicket(ticket));
        feedbackRepository.findByTicket(ticket).ifPresent(feedbackRepository::delete);
        ticketRepository.delete(ticket);
        ticketRepository.flush();

        // Remove the files only once the database has accepted the delete
        for (Path file : files) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException e) {
                System.err.println("Failed to delete file: " + e.getMessage());
            }
        }
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(Paths.get(UPLOAD_DIR));
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory");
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
