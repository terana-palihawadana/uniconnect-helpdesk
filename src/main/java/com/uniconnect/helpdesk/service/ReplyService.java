package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.*;
import com.uniconnect.helpdesk.repository.ReplyRepository;
import com.uniconnect.helpdesk.repository.TicketRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReplyService {

    private final ReplyRepository replyRepository;
    private final SystemNoteService systemNoteService;
    private final TicketHistoryService ticketHistoryService;
    private final TicketRepository ticketRepository;

    private static final String UPLOAD_DIR = "uploads/replies/";

    public ReplyService(ReplyRepository replyRepository,
                        SystemNoteService systemNoteService,
                        TicketHistoryService ticketHistoryService,
                        TicketRepository ticketRepository) {
        this.replyRepository = replyRepository;
        this.systemNoteService = systemNoteService;
        this.ticketHistoryService = ticketHistoryService;
        this.ticketRepository = ticketRepository;
    }

    // Create Reply
    @Transactional
    public Reply createReply(String content,
                             String subject,
                             Ticket ticket,
                             User user,
                             MultipartFile[] files) throws IOException {

        // Check every file before anything is saved
        if (files != null) {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) FileUploads.validate(file);
            }
        }

        Reply reply = new Reply();
        reply.setTicket(ticket);
        reply.setUser(user);
        reply.setContent(content);
        reply.setSubject((subject == null || subject.isBlank())
                ? "Re: " + ticket.getTitle()
                : subject);

        // First save the reply
        Reply saved = replyRepository.save(reply);

        // Then handle attachments
        if (files != null && files.length > 0) {
            saved = addAttachments(saved, files);
        }

        // Ticket history (general log only)
        ticketHistoryService.logHistory(ticket,
                "Reply Created",
                user.getUsername(),
                "A reply was created");

        if (ticket.getStatus() == Ticket.TicketStatus.RESOLVED && ticket.isSubmittedBy(user)) {
            reopen(ticket, user);
        }

        return saved;
    }

    // A student who replies to a resolved ticket still needs help
    private void reopen(Ticket ticket, User student) {
        ticket.setStatus(ticket.getAssignedTo() != null
                ? Ticket.TicketStatus.IN_PROGRESS
                : Ticket.TicketStatus.OPEN);
        ticketRepository.save(ticket);
        systemNoteService.createSystemNote(ticket, null, "Ticket reopened by " + student.getUsername(),
                student, SystemNote.NoteType.TICKET_STATUS);
        ticketHistoryService.logHistory(ticket, "Ticket Reopened", student.getUsername(),
                "The student replied after the ticket was resolved");
    }

    // Read state
    @Transactional
    public void markRead(Ticket ticket, User reader) {
        replyRepository.markRead(ticket, reader);
    }

    public Map<Long, Long> countUnreadByTicket(User reader) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : replyRepository.countUnread(reader)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    // Update Reply
    @Transactional
    public Reply updateReply(Long replyId, String newSubject, String newContent, User actor) {
        Reply reply = replyRepository.findById(replyId)
                .orElseThrow(() -> new IllegalArgumentException("Reply not found with id: " + replyId));

        if (!reply.canEdit(actor)) {
            throw new IllegalStateException("You do not have permission to edit this reply.");
        }

        reply.setSubject((newSubject == null || newSubject.isBlank())
                ? "Re: " + reply.getTicket().getTitle()
                : newSubject);
        reply.setContent(newContent);
        reply.setEdited(true);
        reply.setUpdatedAt(LocalDateTime.now());

        Reply updated = replyRepository.save(reply);

        // System note for Edit
        systemNoteService.createSystemNote(
                reply.getTicket(),
                reply,
                "Reply edited by " + actor.getUsername(),
                actor,
                SystemNote.NoteType.REPLY_EDITED
        );

        // Ticket history (general log only)
        ticketHistoryService.logHistory(reply.getTicket(),
                "Reply Edited",
                actor.getUsername(),
                "A reply was edited");

        return updated;
    }

    // Delete Reply
    @Transactional
    public void deleteReply(Long replyId, User actor) {
        Reply reply = replyRepository.findById(replyId)
                .orElseThrow(() -> new IllegalArgumentException("Reply not found with id: " + replyId));

        if (!reply.canDelete(actor)) {
            throw new IllegalStateException("You do not have permission to delete this reply.");
        }

        Ticket ticket = reply.getTicket();

        // Unlink reply from existing system notes
        List<SystemNote> notes = systemNoteService.getNotesForTicket(ticket);
        for (SystemNote note : notes) {
            if (note.getReply() != null && note.getReply().getId().equals(reply.getId())) {
                note.setReply(null);
                systemNoteService.save(note);
            }
        }

        // Delete reply
        replyRepository.delete(reply);

        // System note for delete
        systemNoteService.createSystemNote(
                ticket,
                null,
                "Reply deleted by " + actor.getUsername(),
                actor,
                SystemNote.NoteType.REPLY_DELETED
        );

        // Ticket history (general log only)
        ticketHistoryService.logHistory(ticket,
                "Reply Deleted",
                actor.getUsername(),
                "A reply was deleted");
    }

    // Getters
    public List<Reply> getRepliesForTicket(Ticket ticket) {
        return replyRepository.findByTicketOrderByCreatedAtAsc(ticket);
    }

    public Reply getReplyById(Long id) {
        return replyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reply not found with id: " + id));
    }

    // Helpers
    private Reply addAttachments(Reply reply, MultipartFile[] files) throws IOException {
        Path uploadPath = Paths.get(UPLOAD_DIR);

        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                String originalName = StringUtils.getFilename(StringUtils.cleanPath(file.getOriginalFilename()));
                Path filePath = uploadPath.resolve(FileUploads.store(file, uploadPath, "reply_"));

                Attachment attachment = new Attachment();
                attachment.setFileName(originalName);
                attachment.setFileType(FileUploads.contentType(originalName));
                attachment.setFileSize(file.getSize());
                attachment.setFilePath(filePath.toString());
                attachment.setReply(reply);

                reply.getAttachments().add(attachment);
            }
        }

        return replyRepository.save(reply);
    }
}
