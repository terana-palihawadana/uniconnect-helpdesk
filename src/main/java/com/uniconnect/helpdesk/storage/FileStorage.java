package com.uniconnect.helpdesk.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

// Where uploaded files are kept. Names are relative, e.g. "attachment_1.pdf" or "replies/reply_1.png".
public interface FileStorage {

    void save(String name, MultipartFile file);

    Optional<Resource> load(String name);

    void delete(String name);

    // Older attachments were saved with their folder, e.g. "uploads\\replies\\reply_1.png" on Windows
    static String cleanName(String name) {
        String clean = name.replace('\\', '/');
        return clean.startsWith("uploads/") ? clean.substring("uploads/".length()) : clean;
    }
}
