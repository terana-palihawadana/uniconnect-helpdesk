package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Attachment;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.AttachmentRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.FileUploads;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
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

import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;

@Controller
@RequestMapping("/attachments")
public class AttachmentController {

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Autowired
    private UserRepository userRepository;

    // View Inline (for browser preview)
    @GetMapping("/reply/{id}")
    public ResponseEntity<Resource> viewReplyAttachment(@PathVariable Long id,
                                                        @AuthenticationPrincipal UserDetails userDetails) {
        Attachment attachment = findViewableAttachment(id, userDetails);

        try {
            Path path = Paths.get(attachment.getFilePath());
            Resource resource = new UrlResource(path.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new RuntimeException("File not found or not readable: " + attachment.getFileName());
            }

            String fileName = attachment.getFileName();
            ContentDisposition.Builder disposition = FileUploads.canOpenInBrowser(fileName)
                    ? ContentDisposition.inline()
                    : ContentDisposition.attachment();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            disposition.filename(fileName, StandardCharsets.UTF_8).build().toString())
                    .contentType(MediaType.parseMediaType(FileUploads.contentType(fileName)))
                    .body(resource);

        } catch (MalformedURLException e) {
            throw new RuntimeException("Error while reading file: " + attachment.getFileName(), e);
        }
    }

    // Download (forced download)
    @GetMapping("/download/{id}")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        Attachment attachment = findViewableAttachment(id, userDetails);

        try {
            Path path = Paths.get(attachment.getFilePath());
            Resource resource = new UrlResource(path.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new RuntimeException("File not found or not readable: " + attachment.getFileName());
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment()
                                    .filename(attachment.getFileName(), StandardCharsets.UTF_8).build().toString())
                    .body(resource);

        } catch (MalformedURLException e) {
            throw new RuntimeException("Error while reading file: " + attachment.getFileName(), e);
        }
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
