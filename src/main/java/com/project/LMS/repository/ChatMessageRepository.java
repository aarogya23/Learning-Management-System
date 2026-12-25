package com.project.LMS.repository;

import com.project.LMS.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
            SELECT m FROM ChatMessage m
            WHERE m.channel = 'DIRECT'
              AND ((m.senderEmail = :userA AND m.recipientEmail = :userB)
                OR (m.senderEmail = :userB AND m.recipientEmail = :userA))
            ORDER BY m.createdAt ASC
            """)
    List<ChatMessage> findDirectConversation(@Param("userA") String userA, @Param("userB") String userB);

    List<ChatMessage> findByChannelOrderByCreatedAtAsc(String channel);

    List<ChatMessage> findByCourseIdOrderByCreatedAtAsc(Long courseId);
}
