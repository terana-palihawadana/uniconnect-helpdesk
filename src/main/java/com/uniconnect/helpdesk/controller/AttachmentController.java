package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Attachment;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.AttachmentRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.FileUploads;
import com.uniconnect.helpdesk.storage.FileStorage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/attachments")
public class AttachmentController {

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileStorage fileStorage;

    // View Inline (for browser preview)
    @GetMapping("/reply/{id}")
    public ResponseEntity<Resource> viewReplyAttachment(@PathVariable Long id,
                                                        @AuthenticationPrincipal UserDetails userDetails) {
        Attachment attachment = findViewableAttachment(id, userDetails);
        return send(attachment, FileUploads.canOpenInBrowser(attachment.getFileName())
                ? ContentDisposition.inline()
                : ContentDisposition.attachment());
    }

    // Download (forced download)
    @GetMapping("/download/{id}")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        return send(findViewableAttachment(id, userDetails), ContentDisposition.attachment());
    }

    private ResponseEntity<Resource> send(Attachment attachment, ContentDisposition.Builder disposition) {
        Resource file = fileStorage.load(attachment.getFilePath())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found"));
        String fileName = attachment.getFileName();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition.filename(fileName, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(FileUploads.contentType(fileName)))
                .body(file);
    }

    private Attachment findViewableAttachment(Long id, UserDetails userDetails) {
        Attachment attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));

        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        if (!attachment.getReply().getTicket().canView(currentUser)) {
            throw new AccessDeniedException("You cannot open this file.");
        }
        return attachment;
    }
}
