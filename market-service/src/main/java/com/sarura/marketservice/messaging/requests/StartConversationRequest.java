package com.sarura.marketservice.messaging.requests;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

// recipientId (a user-management UUID), not recipientEmail: the only real
// entry points that exist on the mobile side today (Product.ownerId, seen
// via ProductCard/product detail's already-stubbed "Message Seller"
// button) hand us a user id, not an email - farmerCard/industryCard were
// checked too but are 100% hardcoded mock data with no backing identifier
// at all (see mobile-side report). The server resolves the recipient's
// real email via UserClient.getUserById before ever touching a
// Conversation row - a client-supplied id is just a lookup key, never
// trusted as identity by itself.
@Data
public class StartConversationRequest {
    @NotNull
    private UUID recipientId;
}
