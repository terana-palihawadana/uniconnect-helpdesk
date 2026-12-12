package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Attachment;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.AttachmentRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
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

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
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

            String contentType = Files.probeContentType(path);
            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + attachment.getFileName() + "\"")
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(resource);

        } catch (MalformedURLException e) {
            throw new RuntimeException("Error while reading file: " + attachment.getFileName(), e);
        } catch (IOException e) {
            throw new RuntimeException("Could not determine file type: " + attachment.getFileName(), e);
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
                            "attachment; filename=\"" + attachment.getFileName() + "\"")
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
