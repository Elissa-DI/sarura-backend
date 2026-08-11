package com.sarura.marketservice.messaging.repositories;

import com.sarura.marketservice.messaging.entities.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IConversationRepository extends JpaRepository<Conversation, UUID> {

    @Query("SELECT c FROM Conversation c WHERE " +
            "c.participantOneEmail = :email OR c.participantTwoEmail = :email " +
            "ORDER BY c.lastMessageAt DESC NULLS LAST")
    List<Conversation> findAllForParticipant(@Param("email") String email);

    @Query("SELECT c FROM Conversation c WHERE " +
            "(c.participantOneEmail = :emailA AND c.participantTwoEmail = :emailB) OR " +
            "(c.participantOneEmail = :emailB AND c.participantTwoEmail = :emailA)")
    Optional<Conversation> findByParticipants(@Param("emailA") String emailA, @Param("emailB") String emailB);
}
