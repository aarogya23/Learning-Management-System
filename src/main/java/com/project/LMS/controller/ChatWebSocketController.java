package com.project.LMS.controller;

import com.project.LMS.dto.ChatAttachmentResponse;
import com.project.LMS.dto.ChatMessageRequest;
import com.project.LMS.model.ChatMessage;
import com.project.LMS.services.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

/**
 * STOMP WebSocket controller routing real-time messages between Admin, Teacher, and Student users.
 */
@Controller
public class ChatWebSocketController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.direct")
    public void sendDirect(@Payload ChatMessageRequest request, Principal principal) {
        ChatAttachmentResponse attachment = toAttachment(request);
        ChatMessage saved = attachment != null
                ? chatService.sendDirectMessage(principal.getName(), request.getRecipientEmail(), request.getContent(), attachment)
                : chatService.sendDirectMessage(principal.getName(), request.getRecipientEmail(), request.getContent());
        messagingTemplate.convertAndSendToUser(saved.getRecipientEmail(), "/queue/messages", saved);
        if (!saved.getSenderEmail().equals(saved.getRecipientEmail())) {
            messagingTemplate.convertAndSendToUser(saved.getSenderEmail(), "/queue/messages", saved);
        }
    }

    @MessageMapping("/chat.broadcast")
    public void sendBroadcast(@Payload ChatMessageRequest request, Principal principal) {
        ChatAttachmentResponse attachment = toAttachment(request);
        ChatMessage saved = attachment != null
                ? chatService.sendBroadcast(principal.getName(), request.getContent(), attachment)
                : chatService.sendBroadcast(principal.getName(), request.getContent());
        messagingTemplate.convertAndSend("/topic/broadcast", saved);
    }

    @MessageMapping("/chat.role")
    public void sendToRole(@Payload ChatMessageRequest request, Principal principal) {
        ChatAttachmentResponse attachment = toAttachment(request);
        ChatMessage saved = attachment != null
                ? chatService.sendRoleMessage(principal.getName(), request.getTargetRole(), request.getContent(), attachment)
                : chatService.sendRoleMessage(principal.getName(), request.getTargetRole(), request.getContent());
        messagingTemplate.convertAndSend("/topic/role." + saved.getTargetRole().name(), saved);
    }

    @MessageMapping("/chat.course.{courseId}")
    public void sendToCourse(
            @DestinationVariable Long courseId,
            @Payload ChatMessageRequest request,
            Principal principal
    ) {
        ChatAttachmentResponse attachment = toAttachment(request);
        ChatMessage saved = attachment != null
                ? chatService.sendCourseMessage(principal.getName(), courseId, request.getContent(), attachment)
                : chatService.sendCourseMessage(principal.getName(), courseId, request.getContent());
        messagingTemplate.convertAndSend("/topic/course." + courseId, saved);
    }

    private ChatAttachmentResponse toAttachment(ChatMessageRequest request) {
        if (request.getAttachmentUrl() == null || request.getAttachmentUrl().isBlank()) {
            return null;
        }
        return new ChatAttachmentResponse(
                request.getAttachmentUrl(),
                request.getAttachmentName(),
                request.getAttachmentType(),
                request.getAttachmentContentType(),
                request.getAttachmentSize()
        );
    }

    @MessageExceptionHandler({IllegalArgumentException.class, SecurityException.class, RuntimeException.class})
    @SendToUser("/queue/errors")
    public Map<String, Object> handleException(Exception ex) {
        int code = (ex instanceof SecurityException) ? 403 : 400;
        String status = (ex instanceof SecurityException) ? "Forbidden" : "Bad Request";
        return Map.of(
                "code", code,
                "status", status,
                "error", ex.getMessage() != null ? ex.getMessage() : "WebSocket error"
        );
    }
}
