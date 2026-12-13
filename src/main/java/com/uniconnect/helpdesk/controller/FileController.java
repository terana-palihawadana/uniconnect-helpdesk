package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.TicketRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.FileUploads;
import com.uniconnect.helpdesk.storage.FileStorage;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class FileController {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final FileStorage fileStorage;

    public FileController(TicketRepository ticketRepository, UserRepository userRepository,
                          FileStorage fileStorage) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.fileStorage = fileStorage;
    }

    @GetMapping("/uploads/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> serveFile(@PathVariable String filename,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        // Only files that belong to a ticket are served
        List<Ticket> tickets = ticketRepository.findByAttachmentPath(filename);
        if (tickets.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        User currentUser = userRepository.findByUsername(userDetails.getUsername());
        if (!tickets.stream().allMatch(ticket -> ticket.canView(currentUser))) {
            throw new AccessDeniedException("You cannot open this file.");
        }

        return fileStorage.load(filename)
                .map(file -> ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                        .contentType(MediaType.parseMediaType(FileUploads.contentType(filename)))
                        .body(file))
                .orElse(ResponseEntity.notFound().build());
    }
}
