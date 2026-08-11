package com.sarura.marketservice.messaging.service;

import com.sarura.marketservice.messaging.dtos.ConversationResponse;
import com.sarura.marketservice.messaging.entities.Conversation;
import com.sarura.marketservice.messaging.entities.Message;
import com.sarura.marketservice.messaging.requests.SendMessageRequest;
import com.sarura.marketservice.messaging.requests.StartConversationRequest;

import java.util.List;
import java.util.UUID;

public interface IMessagingService {

    List<ConversationResponse> getConversations(String authToken);

    Conversation startConversation(StartConversationRequest request, String authToken);

    List<Message> getMessages(UUID conversationId, String authToken);

    Message sendMessage(UUID conversationId, SendMessageRequest request, String authToken);

    void markConversationRead(UUID conversationId, String authToken);
}
