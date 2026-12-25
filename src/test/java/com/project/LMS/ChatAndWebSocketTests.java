package com.project.LMS;

import com.project.LMS.controller.ChatWebSocketController;
import com.project.LMS.dto.ChatMessageRequest;
import com.project.LMS.model.ChatMessage;
import com.project.LMS.model.Course;
import com.project.LMS.model.Role;
import com.project.LMS.model.User;
import com.project.LMS.repository.ChatMessageRepository;
import com.project.LMS.repository.CourseRepository;
import com.project.LMS.repository.UserRepository;
import com.project.LMS.security.JwtUtil;
import com.project.LMS.security.WebSocketAuthInterceptor;
import com.project.LMS.services.ChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatAndWebSocketTests {

    private JwtUtil jwtUtil;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private ChatService chatService;

    @Mock
    private ChatService mockedChatService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatWebSocketController chatWebSocketController;

    private WebSocketAuthInterceptor interceptor;

    private User admin;
    private User teacher;
    private User student;
    private User outsiderStudent;
    private Course course;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "dGhpcyBpcyBhIHZlcnkgc2VjdXJlIGRlZmF1bHQgc2VjcmV0IGtleSBmb3IgbG1zIGp3dCAyNTYgYml0cw==");
        ReflectionTestUtils.setField(jwtUtil, "accessExpirationMs", 900000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpirationMs", 604800000L);

        interceptor = new WebSocketAuthInterceptor();
        ReflectionTestUtils.setField(interceptor, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(interceptor, "chatService", mockedChatService);

        ReflectionTestUtils.setField(chatWebSocketController, "chatService", mockedChatService);

        admin = makeUser(1L, "System Admin", "admin@lms.com", Role.ADMIN);
        teacher = makeUser(2L, "Prof. Ada", "teacher@lms.com", Role.TEACHER);
        student = makeUser(3L, "Alice", "student@lms.com", Role.STUDENT);
        outsiderStudent = makeUser(4L, "Bob", "outsider@lms.com", Role.STUDENT);

        course = new Course();
        course.setId(10L);
        course.setTitle("Spring Boot 101");
        course.setTeacher(teacher);
        course.setStudents(Set.of(student));
    }

    private User makeUser(Long id, String name, String email, Role role) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setEmail(email);
        u.setRole(role);
        return u;
    }

    @Test
    void stompConnectRejectsMissingOrInvalidToken() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(IllegalArgumentException.class,
                () -> interceptor.preSend(msg, mock(MessageChannel.class)));
    }

    @Test
    void stompConnectAuthenticatesValidJwt() {
        String token = jwtUtil.generateAccessToken("teacher@lms.com", "TEACHER");
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        interceptor.preSend(msg, mock(MessageChannel.class));

        assertNotNull(accessor.getUser());
        assertEquals("teacher@lms.com", accessor.getUser().getName());
        Authentication auth = (Authentication) accessor.getUser();
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_TEACHER".equals(a.getAuthority())));
    }

    @Test
    void stompSubscribeEnforcesRoleAndCourseAccess() {
        Authentication studentAuth = new UsernamePasswordAuthenticationToken(
                "student@lms.com", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin@lms.com", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        StompHeaderAccessor forbiddenRole = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        forbiddenRole.setUser(studentAuth);
        forbiddenRole.setDestination("/topic/role.TEACHER");
        assertThrows(SecurityException.class, () -> interceptor.preSend(
                MessageBuilder.createMessage(new byte[0], forbiddenRole.getMessageHeaders()),
                mock(MessageChannel.class)));

        StompHeaderAccessor adminAllowed = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        adminAllowed.setUser(adminAuth);
        adminAllowed.setDestination("/topic/role.TEACHER");
        assertDoesNotThrow(() -> interceptor.preSend(
                MessageBuilder.createMessage(new byte[0], adminAllowed.getMessageHeaders()),
                mock(MessageChannel.class)));

        when(mockedChatService.canAccessCourseChat("student@lms.com", 10L)).thenReturn(true);
        StompHeaderAccessor courseAllowed = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        courseAllowed.setUser(studentAuth);
        courseAllowed.setDestination("/topic/course.10");
        assertDoesNotThrow(() -> interceptor.preSend(
                MessageBuilder.createMessage(new byte[0], courseAllowed.getMessageHeaders()),
                mock(MessageChannel.class)));
    }

    @Test
    void directAndBroadcastAndCourseServiceAuthorization() {
        when(userRepository.findByEmail("admin@lms.com")).thenReturn(Optional.of(admin));
        when(userRepository.findByEmail("student@lms.com")).thenReturn(Optional.of(student));
        when(userRepository.findByEmail("outsider@lms.com")).thenReturn(Optional.of(outsiderStudent));
        when(courseRepository.findById(10L)).thenReturn(Optional.of(course));
        when(chatMessageRepository.save(any(ChatMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        ChatMessage direct = chatService.sendDirectMessage("admin@lms.com", "student@lms.com", "Welcome!");
        assertEquals("DIRECT", direct.getChannel());
        assertEquals("student@lms.com", direct.getRecipientEmail());
        assertEquals(Role.ADMIN, direct.getSenderRole());

        assertThrows(SecurityException.class,
                () -> chatService.sendBroadcast("student@lms.com", "Unauthorized broadcast"));

        ChatMessage adminBroadcast = chatService.sendBroadcast("admin@lms.com", "Maintenance tonight");
        assertEquals("BROADCAST", adminBroadcast.getChannel());

        ChatMessage studentCourseMsg = chatService.sendCourseMessage("student@lms.com", 10L, "Question on lecture 1");
        assertEquals("COURSE", studentCourseMsg.getChannel());
        assertEquals(10L, studentCourseMsg.getCourseId());

        assertThrows(SecurityException.class,
                () -> chatService.sendCourseMessage("outsider@lms.com", 10L, "Let me in"));
    }

    @Test
    void webSocketControllerRoutesMessagesToCorrectDestinations() {
        ChatMessage directMsg = new ChatMessage();
        directMsg.setSenderEmail("teacher@lms.com");
        directMsg.setRecipientEmail("student@lms.com");
        directMsg.setContent("Check your submission");

        when(mockedChatService.sendDirectMessage("teacher@lms.com", "student@lms.com", "Check your submission"))
                .thenReturn(directMsg);

        ChatMessageRequest req = new ChatMessageRequest();
        req.setRecipientEmail("student@lms.com");
        req.setContent("Check your submission");

        chatWebSocketController.sendDirect(req, () -> "teacher@lms.com");

        verify(messagingTemplate).convertAndSendToUser("student@lms.com", "/queue/messages", directMsg);
        verify(messagingTemplate).convertAndSendToUser("teacher@lms.com", "/queue/messages", directMsg);

        ChatMessage roleMsg = new ChatMessage();
        roleMsg.setTargetRole(Role.STUDENT);
        roleMsg.setContent("Exam tomorrow");
        when(mockedChatService.sendRoleMessage("admin@lms.com", Role.STUDENT, "Exam tomorrow"))
                .thenReturn(roleMsg);

        ChatMessageRequest roleReq = new ChatMessageRequest();
        roleReq.setTargetRole(Role.STUDENT);
        roleReq.setContent("Exam tomorrow");
        chatWebSocketController.sendToRole(roleReq, () -> "admin@lms.com");

        verify(messagingTemplate).convertAndSend("/topic/role.STUDENT", roleMsg);
    }
}
