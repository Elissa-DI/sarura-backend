package com.sarura.notifcation_service.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Raw WebSocket (not STOMP) push for live notification delivery - a single
 * TextWebSocketHandler tracking open sessions per farmer email, rather than
 * the full Spring STOMP message-broker stack, since this only ever needs
 * server-to-client push (the mobile client never sends anything meaningful
 * back over the socket). Identity is resolved once at handshake time by
 * NotificationHandshakeInterceptor (reusing the existing UserClient - same
 * "forward the token to user-management" pattern every REST endpoint here
 * already uses) and stashed in the session attributes, not re-derived per
 * message.
 */
@Component
@Slf4j
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    public static final String EMAIL_ATTRIBUTE = "email";

    private final Map<String, Set<WebSocketSession>> sessionsByEmail = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String email = (String) session.getAttributes().get(EMAIL_ATTRIBUTE);
        if (email == null) {
            closeQuietly(session, CloseStatus.POLICY_VIOLATION);
            return;
        }
        sessionsByEmail.computeIfAbsent(email, k -> ConcurrentHashMap.newKeySet()).add(session);
        log.info("Notification WebSocket connected for {} ({} active session(s))", email, sessionsByEmail.get(email).size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String email = (String) session.getAttributes().get(EMAIL_ATTRIBUTE);
        if (email == null) return;
        Set<WebSocketSession> sessions = sessionsByEmail.get(email);
        if (sessions == null) return;
        sessions.remove(session);
        if (sessions.isEmpty()) {
            sessionsByEmail.remove(email);
        }
    }

    /** Push to one farmer's own ALERT notifications - all of their open sessions (e.g. multiple devices). */
    public void sendToUser(String email, String jsonPayload) {
        Set<WebSocketSession> sessions = sessionsByEmail.get(email);
        if (sessions == null || sessions.isEmpty()) return;
        sessions.forEach(session -> sendSafely(session, jsonPayload));
    }

    /** Push a broadcast (NEWS/SYSTEM) notification to every currently-connected session. */
    public void broadcast(String jsonPayload) {
        sessionsByEmail.values().forEach(sessions -> sessions.forEach(session -> sendSafely(session, jsonPayload)));
    }

    private void sendSafely(WebSocketSession session, String payload) {
        if (!session.isOpen()) return;
        try {
            session.sendMessage(new TextMessage(payload));
        } catch (IOException e) {
            log.warn("Failed to push a notification over WebSocket: {}", e.getMessage());
        }
    }

    private void closeQuietly(WebSocketSession session, CloseStatus status) {
        try {
            session.close(status);
        } catch (IOException ignored) {
        }
    }
}
