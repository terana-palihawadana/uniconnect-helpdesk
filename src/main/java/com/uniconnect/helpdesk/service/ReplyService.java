package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.*;
import com.uniconnect.helpdesk.repository.ReplyRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReplyService {

    private final ReplyRepository replyRepository;
    private final SystemNoteService systemNoteService;
    private final TicketHistoryService ticketHistoryService;

    private static final String UPLOAD_DIR = "uploads/replies/";

    public ReplyService(ReplyRepository replyRepository,
                        SystemNoteService systemNoteService,
                        TicketHistoryService ticketHistoryService) {
        this.replyRepository = replyRepository;
        this.systemNoteService = systemNoteService;
        this.ticketHistoryService = ticketHistoryService;
    }

    // ==================== CREATE ====================
    @Transactional
    public Reply createReply(String content,
                             String subject,
                             Ticket ticket,
                             User user,
                             MultipartFile[] files) throws IOException {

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

        // ✅ Ticket history (general log only)
        ticketHistoryService.logHistory(ticket,
                "Reply Created",
                user.getUsername(),
                "A reply was created");

        return saved;
    }

    // ==================== UPDATE ====================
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

        // ✅ System note for edit
        systemNoteService.createSystemNote(
                reply.getTicket(),
                reply,
                "Reply edited by " + actor.getUsername(),
                actor,
                SystemNote.NoteType.REPLY_EDITED
        );

        // ✅ Ticket history (general log only)
        ticketHistoryService.logHistory(reply.getTicket(),
                "Reply Edited",
                actor.getUsername(),
                "A reply was edited");

        return updated;
    }

    // ==================== DELETE ====================
    @Transactional
    public void deleteReply(Long replyId, User actor) {
        Reply reply = replyRepository.findById(replyId)
                .orElseThrow(() -> new IllegalArgumentException("Reply not found with id: " + replyId));

        if (!reply.canDelete(actor)) {
            throw new IllegalStateException("You do not have permission to delete this reply.");
        }

        // Delete attached files from disk
        if (reply.getAttachments() != null) {
            for (Attachment attachment : reply.getAttachments()) {
                try {
                    Files.deleteIfExists(Paths.get(attachment.getFilePath()));
                } catch (IOException e) {
                    System.err.println("Failed to delete attachment: " + attachment.getFilePath());
                }
            }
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

        // ✅ System note for delete
        systemNoteService.createSystemNote(
                ticket,
                null,
                "Reply deleted by " + actor.getUsername(),
                actor,
                SystemNote.NoteType.REPLY_DELETED
        );

        // ✅ Ticket history (general log only)
        ticketHistoryService.logHistory(ticket,
                "Reply Deleted",
                actor.getUsername(),
                "A reply was deleted");
    }

    // ==================== GETTERS ====================
    public List<Reply> getRepliesForTicket(Ticket ticket) {
        return replyRepository.findByTicketOrderByCreatedAtAsc(ticket);
    }

    public Reply getReplyById(Long id) {
        return replyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reply not found with id: " + id));
    }

    // ==================== HELPERS ====================
    private Reply addAttachments(Reply reply, MultipartFile[] files) throws IOException {
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                String originalName = file.getOriginalFilename();
                String extension = (originalName != null && originalName.contains("."))
                        ? originalName.substring(originalName.lastIndexOf("."))
                        : "";
                String uniqueName = "reply_" + System.currentTimeMillis() + extension;

                Path filePath = uploadPath.resolve(uniqueName);
                Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

                Attachment attachment = new Attachment();
                attachment.setFileName(originalName);
                attachment.setFileType(file.getContentType());
                attachment.setFileSize(file.getSize());
                attachment.setFilePath(filePath.toString());
                attachment.setReply(reply);

                reply.getAttachments().add(attachment);
            }
        }

        return replyRepository.save(reply);
    }
}
