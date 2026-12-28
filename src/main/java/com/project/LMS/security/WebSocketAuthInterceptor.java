package com.project.LMS.security;

import com.project.LMS.services.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Authenticates STOMP CONNECT frames using JWT access tokens and enforces role and course
 * membership checks on STOMP SUBSCRIBE frames.
 */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ChatService chatService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = extractToken(accessor);
            if (token == null || !jwtUtil.isTokenValid(token, "access")) {
                throw new IllegalArgumentException("Invalid, expired, or missing accessToken");
            }

            String email = jwtUtil.extractEmail(token);
            String role = jwtUtil.extractRole(token);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    email,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role))
            );
            accessor.setUser(auth);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        }

        return message;
    }

    private String extractToken(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null) {
            header = accessor.getFirstNativeHeader("authorization");
        }
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        String rawToken = accessor.getFirstNativeHeader("token");
        return (rawToken != null && !rawToken.isBlank()) ? rawToken : null;
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof Authentication auth)) {
            throw new SecurityException("Unauthenticated WebSocket subscription");
        }

        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }

        boolean isAdmin = hasRole(auth, "ROLE_ADMIN");

        if (destination.startsWith("/topic/role.")) {
            String targetRole = destination.substring("/topic/role.".length());
            if (!isAdmin && !hasRole(auth, "ROLE_" + targetRole)) {
                throw new SecurityException("Not authorized to subscribe to role channel: " + targetRole);
            }
        } else if (destination.startsWith("/topic/course.")) {
            String courseIdRaw = destination.substring("/topic/course.".length());
            try {
                Long courseId = Long.parseLong(courseIdRaw);
                if (!chatService.canAccessCourseChat(auth.getName(), courseId)) {
                    throw new SecurityException("Not authorized to subscribe to course chat: " + courseId);
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid course destination: " + destination);
            }
        }
    }

    private boolean hasRole(Authentication auth, String roleAuthority) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> roleAuthority.equals(a.getAuthority()));
    }
}
