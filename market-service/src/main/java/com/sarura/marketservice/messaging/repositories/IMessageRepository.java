package com.sarura.marketservice.messaging.repositories;

import com.sarura.marketservice.messaging.entities.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IMessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByConversationIdOrderBySentAtAsc(UUID conversationId);

    long countByConversationIdAndSenderEmailNotAndReadFalse(UUID conversationId, String senderEmail);

    List<Message> findByConversationIdAndSenderEmailNotAndReadFalse(UUID conversationId, String senderEmail);
}
