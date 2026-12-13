package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.storage.FileStorage;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

// Shared rules for ticket and reply attachments
public final class FileUploads {

    private static final long MAX_SIZE = 5 * 1024 * 1024;

    // The type is decided by the extension, because the type sent by the browser can be faked
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "gif", "image/gif",
            "webp", "image/webp",
            "bmp", "image/bmp",
            "pdf", "application/pdf",
            "doc", "application/msword",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private FileUploads() {
    }

    public static void validate(MultipartFile file) {
        if (!ALLOWED_TYPES.containsKey(extension(file.getOriginalFilename()))) {
            throw new IllegalArgumentException("Invalid file type. Only images (JPG, PNG, GIF, WebP, BMP), PDFs, and Word documents are allowed");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("File size exceeds 5MB limit");
        }
    }

    // Saves the file under a random name and returns that name
    public static String store(MultipartFile file, FileStorage storage, String prefix) {
        validate(file);
        String name = prefix + UUID.randomUUID() + "." + extension(file.getOriginalFilename());
        storage.save(name, file);
        return name;
    }

    public static String contentType(String fileName) {
        return ALLOWED_TYPES.getOrDefault(extension(fileName), "application/octet-stream");
    }

    // Only images and PDFs open in the browser; everything else is downloaded
    public static boolean canOpenInBrowser(String fileName) {
        String type = contentType(fileName);
        return type.startsWith("image/") || type.equals("application/pdf");
    }

    private static String extension(String fileName) {
        String extension = StringUtils.getFilenameExtension(fileName);
        return extension == null ? "" : extension.toLowerCase(Locale.ROOT);
    }
}
