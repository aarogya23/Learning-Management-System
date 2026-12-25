package com.project.LMS.controller;

import com.project.LMS.model.Role;
import com.project.LMS.services.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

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
}
