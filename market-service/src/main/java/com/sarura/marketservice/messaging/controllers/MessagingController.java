package com.sarura.marketservice.messaging.controllers;

import com.sarura.marketservice.domains.ApiResponse;
import com.sarura.marketservice.messaging.dtos.ConversationResponse;
import com.sarura.marketservice.messaging.entities.Conversation;
import com.sarura.marketservice.messaging.entities.Message;
import com.sarura.marketservice.messaging.requests.SendMessageRequest;
import com.sarura.marketservice.messaging.requests.StartConversationRequest;
import com.sarura.marketservice.messaging.service.impls.MessagingServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// No independent auth here either - every endpoint forwards the caller's
// raw Authorization header to MessagingServiceImpl, which resolves
// identity via UserClient -> user-management's /me, same posture as
// ProductController/IndustryRequirementController in this same service.
@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessagingController {

    private final MessagingServiceImpl messagingService;

    @GetMapping(path = "/conversations", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> getConversations(
            @RequestHeader("Authorization") String authHeader
    ) {
        List<ConversationResponse> response = this.messagingService.getConversations(authHeader);
        return new ApiResponse<>(HttpStatus.OK, "Conversations retrieved successfully", response).toResponseEntity();
    }

    @PostMapping(path = "/conversations", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Conversation>> startConversation(
            @Valid @RequestBody StartConversationRequest request,
            @RequestHeader("Authorization") String authHeader
    ) {
        Conversation response = this.messagingService.startConversation(request, authHeader);
        return new ApiResponse<>(HttpStatus.CREATED, "Conversation ready", response).toResponseEntity();
    }

    @GetMapping(path = "/conversations/{conversationId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<List<Message>>> getMessages(
            @PathVariable UUID conversationId,
            @RequestHeader("Authorization") String authHeader
    ) {
        List<Message> response = this.messagingService.getMessages(conversationId, authHeader);
        return new ApiResponse<>(HttpStatus.OK, "Messages retrieved successfully", response).toResponseEntity();
    }

    @PostMapping(path = "/conversations/{conversationId}/messages", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Message>> sendMessage(
            @PathVariable UUID conversationId,
            @Valid @RequestBody SendMessageRequest request,
            @RequestHeader("Authorization") String authHeader
    ) {
        Message response = this.messagingService.sendMessage(conversationId, request, authHeader);
        return new ApiResponse<>(HttpStatus.CREATED, "Message sent successfully", response).toResponseEntity();
    }

    @PatchMapping(path = "/conversations/{conversationId}/read", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Object>> markConversationRead(
            @PathVariable UUID conversationId,
            @RequestHeader("Authorization") String authHeader
    ) {
        this.messagingService.markConversationRead(conversationId, authHeader);
        return new ApiResponse<>(HttpStatus.OK, "Conversation marked as read", null).toResponseEntity();
    }
}
