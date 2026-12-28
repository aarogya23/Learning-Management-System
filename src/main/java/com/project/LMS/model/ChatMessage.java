package com.project.LMS.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Represents a persisted chat message (direct, broadcast, role-based, or course-scoped)
 * with optional file, image, or video attachment metadata.
 */
@Entity
@Table(name = "chat_message")
@Getter
@Setter
@NoArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String senderEmail;

    @Column(nullable = false)
    private String senderName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role senderRole;

    private String recipientEmail;

    @Enumerated(EnumType.STRING)
    private Role targetRole;

    private Long courseId;

    @Column(nullable = false)
    private String channel;

    @Column(columnDefinition = "TEXT")
    private String content;

    private String attachmentUrl;

    private String attachmentName;

    private String attachmentType;

    private String attachmentContentType;

    private Long attachmentSize;

    private LocalDateTime createdAt = LocalDateTime.now();
}
