package com.project.LMS.controller;

import com.project.LMS.dto.ChatAttachmentResponse;
import com.project.LMS.model.ChatMessage;
import com.project.LMS.model.Role;
import com.project.LMS.services.ChatAttachmentService;
import com.project.LMS.services.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * REST endpoints for chat contacts, message history, and multipart file/image/video (<10MB) uploads.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private ChatAttachmentService chatAttachmentService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping("/contacts")
    public ResponseEntity<?> getContacts(Authentication auth) {
        return ResponseEntity.ok(chatService.getContacts(auth.getName()));
    }

    @GetMapping("/direct")
    public ResponseEntity<?> getDirectConversation(
            @RequestParam("with") String otherEmail,
            Authentication auth
    ) {
        try {
            return ResponseEntity.ok(chatService.getDirectConversation(auth.getName(), otherEmail));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/broadcast")
    public ResponseEntity<?> getBroadcastHistory() {
        return ResponseEntity.ok(chatService.getBroadcastHistory());
    }

    @GetMapping("/role/{role}")
    public ResponseEntity<?> getRoleHistory(@PathVariable Role role, Authentication auth) {
        try {
            return ResponseEntity.ok(chatService.getRoleHistory(auth.getName(), role));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/course/{courseId}")
    public ResponseEntity<?> getCourseHistory(@PathVariable Long courseId, Authentication auth) {
        try {
            return ResponseEntity.ok(chatService.getCourseHistory(auth.getName(), courseId));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadAttachment(@RequestPart("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(chatAttachmentService.store(file));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/attachments/{fileName}")
    public ResponseEntity<?> downloadAttachment(@PathVariable String fileName) {
        try {
            Resource resource = chatAttachmentService.loadAsResource(fileName);
            String contentType = chatAttachmentService.detectContentType(fileName);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                    .body(resource);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/direct/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> sendDirectWithAttachment(
            @RequestParam("recipientEmail") String recipientEmail,
            @RequestParam(value = "content", required = false) String content,
            @RequestPart("file") MultipartFile file,
            Authentication auth
    ) {
        try {
            ChatAttachmentResponse attachment = chatAttachmentService.store(file);
            ChatMessage saved = chatService.sendDirectMessage(auth.getName(), recipientEmail, content, attachment);
            messagingTemplate.convertAndSendToUser(saved.getRecipientEmail(), "/queue/messages", saved);
            if (!saved.getSenderEmail().equals(saved.getRecipientEmail())) {
                messagingTemplate.convertAndSendToUser(saved.getSenderEmail(), "/queue/messages", saved);
            }
            return ResponseEntity.ok(saved);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/broadcast/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> sendBroadcastWithAttachment(
            @RequestParam(value = "content", required = false) String content,
            @RequestPart("file") MultipartFile file,
            Authentication auth
    ) {
        try {
            ChatAttachmentResponse attachment = chatAttachmentService.store(file);
            ChatMessage saved = chatService.sendBroadcast(auth.getName(), content, attachment);
            messagingTemplate.convertAndSend("/topic/broadcast", saved);
            return ResponseEntity.ok(saved);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/role/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> sendRoleWithAttachment(
            @RequestParam("targetRole") Role targetRole,
            @RequestParam(value = "content", required = false) String content,
            @RequestPart("file") MultipartFile file,
            Authentication auth
    ) {
        try {
            ChatAttachmentResponse attachment = chatAttachmentService.store(file);
            ChatMessage saved = chatService.sendRoleMessage(auth.getName(), targetRole, content, attachment);
            messagingTemplate.convertAndSend("/topic/role." + saved.getTargetRole().name(), saved);
            return ResponseEntity.ok(saved);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/course/{courseId}/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> sendCourseWithAttachment(
            @PathVariable Long courseId,
            @RequestParam(value = "content", required = false) String content,
            @RequestPart("file") MultipartFile file,
            Authentication auth
    ) {
        try {
            ChatAttachmentResponse attachment = chatAttachmentService.store(file);
            ChatMessage saved = chatService.sendCourseMessage(auth.getName(), courseId, content, attachment);
            messagingTemplate.convertAndSend("/topic/course." + courseId, saved);
            return ResponseEntity.ok(saved);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<?> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "File size must be less than 10MB"));
    }
}
