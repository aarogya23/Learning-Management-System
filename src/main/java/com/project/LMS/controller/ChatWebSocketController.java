package com.project.LMS.controller;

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

@Controller
public class ChatWebSocketController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.direct")
    public void sendDirect(@Payload ChatMessageRequest request, Principal principal) {
        ChatMessage saved = chatService.sendDirectMessage(
                principal.getName(),
                request.getRecipientEmail(),
                request.getContent()
        );
        messagingTemplate.convertAndSendToUser(saved.getRecipientEmail(), "/queue/messages", saved);
        if (!saved.getSenderEmail().equals(saved.getRecipientEmail())) {
            messagingTemplate.convertAndSendToUser(saved.getSenderEmail(), "/queue/messages", saved);
        }
    }

    @MessageMapping("/chat.broadcast")
    public void sendBroadcast(@Payload ChatMessageRequest request, Principal principal) {
        ChatMessage saved = chatService.sendBroadcast(principal.getName(), request.getContent());
        messagingTemplate.convertAndSend("/topic/broadcast", saved);
    }

    @MessageMapping("/chat.role")
    public void sendToRole(@Payload ChatMessageRequest request, Principal principal) {
        ChatMessage saved = chatService.sendRoleMessage(
                principal.getName(),
                request.getTargetRole(),
                request.getContent()
        );
        messagingTemplate.convertAndSend("/topic/role." + saved.getTargetRole().name(), saved);
    }

    @MessageMapping("/chat.course.{courseId}")
    public void sendToCourse(
            @DestinationVariable Long courseId,
            @Payload ChatMessageRequest request,
            Principal principal
    ) {
        ChatMessage saved = chatService.sendCourseMessage(
                principal.getName(),
                courseId,
                request.getContent()
        );
        messagingTemplate.convertAndSend("/topic/course." + courseId, saved);
    }

    @MessageExceptionHandler({IllegalArgumentException.class, SecurityException.class, RuntimeException.class})
    @SendToUser("/queue/errors")
    public Map<String, String> handleException(Exception ex) {
        return Map.of("error", ex.getMessage() != null ? ex.getMessage() : "WebSocket error");
    }
}
