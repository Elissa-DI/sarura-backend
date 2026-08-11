package com.sarura.marketservice.messaging.service.impls;

import com.sarura.marketservice.client.UserClient;
import com.sarura.marketservice.client.dto.UserResponse;
import com.sarura.marketservice.exceptions.BadRequestException;
import com.sarura.marketservice.messaging.dtos.ConversationResponse;
import com.sarura.marketservice.messaging.dtos.ParticipantInfo;
import com.sarura.marketservice.messaging.entities.Conversation;
import com.sarura.marketservice.messaging.entities.Message;
import com.sarura.marketservice.messaging.exceptions.ForbiddenException;
import com.sarura.marketservice.messaging.repositories.IConversationRepository;
import com.sarura.marketservice.messaging.repositories.IMessageRepository;
import com.sarura.marketservice.messaging.requests.SendMessageRequest;
import com.sarura.marketservice.messaging.requests.StartConversationRequest;
import com.sarura.marketservice.messaging.service.IMessagingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessagingServiceImpl implements IMessagingService {

    private final IConversationRepository conversationRepository;
    private final IMessageRepository messageRepository;
    private final UserClient userClient;

    @Override
    public List<ConversationResponse> getConversations(String authToken) {
        String currentEmail = userClient.getCurrentUserEmail(authToken);
        List<Conversation> conversations = conversationRepository.findAllForParticipant(currentEmail);

        return conversations.stream().map(conversation -> {
            String otherEmail = otherParticipant(conversation, currentEmail);
            ParticipantInfo participantInfo = resolveParticipantInfo(otherEmail, authToken);
            long unread = messageRepository.countByConversationIdAndSenderEmailNotAndReadFalse(
                    conversation.getId(), currentEmail);

            return ConversationResponse.builder()
                    .id(conversation.getId())
                    .otherParticipant(participantInfo)
                    .lastMessageAt(conversation.getLastMessageAt())
                    .unreadCount(unread)
                    .build();
        }).collect(Collectors.toList());
    }

    @Override
    public Conversation startConversation(StartConversationRequest request, String authToken) {
        String currentEmail = userClient.getCurrentUserEmail(authToken);
        UserResponse.UserData recipient = userClient.getUserById(request.getRecipientId(), authToken);

        if (recipient == null || recipient.getEmail() == null) {
            throw new BadRequestException("Recipient not found");
        }

        String recipientEmail = recipient.getEmail();

        if (recipientEmail.equalsIgnoreCase(currentEmail)) {
            throw new BadRequestException("Cannot start a conversation with yourself");
        }

        return conversationRepository.findByParticipants(currentEmail, recipientEmail)
                .orElseGet(() -> conversationRepository.save(
                        Conversation.builder()
                                .participantOneEmail(currentEmail)
                                .participantTwoEmail(recipientEmail)
                                .lastMessageAt(LocalDateTime.now())
                                .build()
                ));
    }

    @Override
    public List<Message> getMessages(UUID conversationId, String authToken) {
        String currentEmail = userClient.getCurrentUserEmail(authToken);
        Conversation conversation = getConversationOrThrow(conversationId);
        assertParticipant(conversation, currentEmail);

        return messageRepository.findByConversationIdOrderBySentAtAsc(conversationId);
    }

    @Override
    public Message sendMessage(UUID conversationId, SendMessageRequest request, String authToken) {
        String currentEmail = userClient.getCurrentUserEmail(authToken);
        Conversation conversation = getConversationOrThrow(conversationId);
        assertParticipant(conversation, currentEmail);

        Message message = Message.builder()
                .conversationId(conversationId)
                .senderEmail(currentEmail)
                .body(request.getBody())
                .sentAt(LocalDateTime.now())
                .read(false)
                .build();

        Message saved = messageRepository.save(message);

        conversation.setLastMessageAt(saved.getSentAt());
        conversationRepository.save(conversation);

        return saved;
    }

    @Override
    public void markConversationRead(UUID conversationId, String authToken) {
        String currentEmail = userClient.getCurrentUserEmail(authToken);
        Conversation conversation = getConversationOrThrow(conversationId);
        assertParticipant(conversation, currentEmail);

        List<Message> unread = messageRepository.findByConversationIdAndSenderEmailNotAndReadFalse(
                conversationId, currentEmail);
        unread.forEach(message -> message.setRead(true));
        messageRepository.saveAll(unread);
    }

    private Conversation getConversationOrThrow(UUID conversationId) {
        return conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BadRequestException("Conversation not found"));
    }

    private void assertParticipant(Conversation conversation, String email) {
        if (!conversation.getParticipantOneEmail().equalsIgnoreCase(email)
                && !conversation.getParticipantTwoEmail().equalsIgnoreCase(email)) {
            throw new ForbiddenException("You are not a participant in this conversation");
        }
    }

    private String otherParticipant(Conversation conversation, String currentEmail) {
        return conversation.getParticipantOneEmail().equalsIgnoreCase(currentEmail)
                ? conversation.getParticipantTwoEmail()
                : conversation.getParticipantOneEmail();
    }

    private ParticipantInfo resolveParticipantInfo(String email, String authToken) {
        UserResponse.UserData user = userClient.getUserByEmail(email, authToken);
        if (user == null) {
            return ParticipantInfo.builder().email(email).build();
        }
        return ParticipantInfo.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();
    }
}
