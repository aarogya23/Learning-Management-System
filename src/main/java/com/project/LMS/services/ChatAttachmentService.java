package com.project.LMS.services;

import com.project.LMS.dto.ChatAttachmentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Handles validation, disk storage, and retrieval of chat attachments (files, images, videos)
 * up to 10MB while blocking unsafe executable extensions and path traversal.
 */
@Service
public class ChatAttachmentService {

    public static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024; // 10 MB

    private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
            ".exe", ".bat", ".cmd", ".sh", ".msi", ".ps1", ".vbs", ".scr"
    );

    private final Path uploadRoot;

    public ChatAttachmentService(@Value("${app.upload.chat-dir:uploads/chat}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public ChatAttachmentResponse store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Attachment file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size must be less than 10MB");
        }

        String originalName = StringUtils.cleanPath(
                Objects.requireNonNullElse(file.getOriginalFilename(), "file")
        );
        if (originalName.contains("..")) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String extension = extractSafeExtension(originalName);
        if (BLOCKED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Executable file types are not allowed");
        }

        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }
        String attachmentType = resolveAttachmentType(contentType);

        String storedFileName = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(uploadRoot);
            Path target = uploadRoot.resolve(storedFileName).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new IllegalArgumentException("Invalid storage path");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to store attachment", e);
        }

        return new ChatAttachmentResponse(
                "/api/chat/attachments/" + storedFileName,
                originalName,
                attachmentType,
                contentType,
                file.getSize()
        );
    }

    public Resource loadAsResource(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()
                || storedFileName.contains("..")
                || storedFileName.contains("/")
                || storedFileName.contains("\\")) {
            throw new IllegalArgumentException("Invalid attachment name");
        }

        Path filePath = uploadRoot.resolve(storedFileName).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new RuntimeException("Attachment not found");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new RuntimeException("Attachment not readable");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new RuntimeException("Attachment not found", e);
        }
    }

    public String detectContentType(String storedFileName) {
        try {
            Path filePath = uploadRoot.resolve(storedFileName).normalize();
            String probed = Files.probeContentType(filePath);
            return probed != null ? probed : "application/octet-stream";
        } catch (IOException e) {
            return "application/octet-stream";
        }
    }

    private String resolveAttachmentType(String contentType) {
        String lower = contentType.toLowerCase(Locale.ROOT);
        if (lower.startsWith("image/")) {
            return "IMAGE";
        }
        if (lower.startsWith("video/")) {
            return "VIDEO";
        }
        return "FILE";
    }

    private String extractSafeExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        String ext = filename.substring(dot);
        return ext.length() <= 16 ? ext : "";
    }
}
