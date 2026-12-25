package com.project.LMS.services;

import com.project.LMS.dto.ChatContactDto;
import com.project.LMS.model.ChatMessage;
import com.project.LMS.model.Course;
import com.project.LMS.model.Role;
import com.project.LMS.model.User;
import com.project.LMS.repository.ChatMessageRepository;
import com.project.LMS.repository.CourseRepository;
import com.project.LMS.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    public ChatMessage sendDirectMessage(String senderEmail, String recipientEmail, String content) {
        validateContent(content);
        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new IllegalArgumentException("Recipient email is required");
        }
        User sender = getUserByEmail(senderEmail);
        User recipient = userRepository.findByEmail(recipientEmail.trim())
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        ChatMessage message = buildBaseMessage(sender, "DIRECT", content);
        message.setRecipientEmail(recipient.getEmail());
        return chatMessageRepository.save(message);
    }

    public ChatMessage sendBroadcast(String senderEmail, String content) {
        validateContent(content);
        User sender = getUserByEmail(senderEmail);
        if (sender.getRole() == Role.STUDENT) {
            throw new SecurityException("Only admins and teachers can send global broadcasts");
        }

        ChatMessage message = buildBaseMessage(sender, "BROADCAST", content);
        return chatMessageRepository.save(message);
    }

    public ChatMessage sendRoleMessage(String senderEmail, Role targetRole, String content) {
        validateContent(content);
        if (targetRole == null) {
            throw new IllegalArgumentException("Target role is required");
        }
        User sender = getUserByEmail(senderEmail);

        ChatMessage message = buildBaseMessage(sender, "ROLE_" + targetRole.name(), content);
        message.setTargetRole(targetRole);
        return chatMessageRepository.save(message);
    }

    @Transactional
    public ChatMessage sendCourseMessage(String senderEmail, Long courseId, String content) {
        validateContent(content);
        User sender = getUserByEmail(senderEmail);
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        if (!isCourseMemberOrAdmin(sender, course)) {
            throw new SecurityException("You are not authorized to message in this course");
        }

        ChatMessage message = buildBaseMessage(sender, "COURSE", content);
        message.setCourseId(courseId);
        return chatMessageRepository.save(message);
    }

    public List<ChatMessage> getDirectConversation(String userEmail, String otherEmail) {
        getUserByEmail(userEmail);
        User other = userRepository.findByEmail(otherEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return chatMessageRepository.findDirectConversation(userEmail, other.getEmail());
    }

    public List<ChatMessage> getBroadcastHistory() {
        return chatMessageRepository.findByChannelOrderByCreatedAtAsc("BROADCAST");
    }

    public List<ChatMessage> getRoleHistory(String userEmail, Role targetRole) {
        User user = getUserByEmail(userEmail);
        if (user.getRole() != Role.ADMIN && user.getRole() != targetRole) {
            throw new SecurityException("You are not authorized to view this role channel");
        }
        return chatMessageRepository.findByChannelOrderByCreatedAtAsc("ROLE_" + targetRole.name());
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> getCourseHistory(String userEmail, Long courseId) {
        User user = getUserByEmail(userEmail);
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        if (!isCourseMemberOrAdmin(user, course)) {
            throw new SecurityException("You are not authorized to view this course chat");
        }
        return chatMessageRepository.findByCourseIdOrderByCreatedAtAsc(courseId);
    }

    @Transactional(readOnly = true)
    public boolean canAccessCourseChat(String userEmail, Long courseId) {
        User user = userRepository.findByEmail(userEmail).orElse(null);
        Course course = courseRepository.findById(courseId).orElse(null);
        return user != null && course != null && isCourseMemberOrAdmin(user, course);
    }

    public List<ChatContactDto> getContacts(String userEmail) {
        return userRepository.findAll().stream()
                .filter(u -> !u.getEmail().equalsIgnoreCase(userEmail))
                .map(u -> new ChatContactDto(u.getId(), u.getFullName(), u.getEmail(), u.getRole()))
                .toList();
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private void validateContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Message content cannot be empty");
        }
    }

    private ChatMessage buildBaseMessage(User sender, String channel, String content) {
        ChatMessage message = new ChatMessage();
        message.setSenderEmail(sender.getEmail());
        message.setSenderName(sender.getFullName());
        message.setSenderRole(sender.getRole());
        message.setChannel(channel);
        message.setContent(content.trim());
        return message;
    }

    private boolean isCourseMemberOrAdmin(User user, Course course) {
        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        if (course.getTeacher() != null && course.getTeacher().getId().equals(user.getId())) {
            return true;
        }
        return course.getStudents().stream()
                .anyMatch(student -> student.getId().equals(user.getId()));
    }
}
