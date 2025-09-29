package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "attachments")
@Data
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ===== File Metadata =====

    /** Original file name as uploaded by the user */
    @Column(nullable = false, length = 255)
    private String fileName;

    /** MIME type or extension (e.g., "application/pdf", "image/png") */
    @Column(nullable = false, length = 100)
    private String fileType;

    /** File size in bytes */
    @Column(nullable = false)
    private Long fileSize;

    /** Path or URL where the file is stored (local FS, S3, etc.) */
    @Column(nullable = false, length = 500)
    private String filePath;

    // ===== Relationships =====

    /** Each attachment belongs to one reply */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reply_id", nullable = false)
    private Reply reply;
}
