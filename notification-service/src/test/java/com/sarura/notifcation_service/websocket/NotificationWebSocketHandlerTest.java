package com.sarura.notifcation_service.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the session-registry bookkeeping in
 * NotificationWebSocketHandler - connect, disconnect, multiple sessions per
 * email, and the sendToUser (per-user) vs. broadcast (everyone) push
 * distinction. No real network connection is used; WebSocketSession is
 * faked/mocked and identity is stashed directly into its attribute map, the
 * same way NotificationHandshakeInterceptor does it for real.
 */
class NotificationWebSocketHandlerTest {

    private NotificationWebSocketHandler handler;

    @BeforeEach
    void setUp() {
        handler = new NotificationWebSocketHandler();
    }

    private WebSocketSession fakeSession(String email) {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        if (email != null) {
            attributes.put(NotificationWebSocketHandler.EMAIL_ATTRIBUTE, email);
        }
        when(session.getAttributes()).thenReturn(attributes);
        lenientIsOpen(session);
        return session;
    }

    private void lenientIsOpen(WebSocketSession session) {
        try {
            when(session.isOpen()).thenReturn(true);
        } catch (Exception ignored) {
            // isOpen() doesn't actually throw a checked exception, kept
            // defensive only in case that ever changes.
        }
    }

    @Test
    void afterConnectionEstablished_withNoEmailAttribute_closesTheSessionAndDoesNotTrackIt() throws Exception {
        WebSocketSession session = fakeSession(null);

        handler.afterConnectionEstablished(session);

        verify(session).close(CloseStatus.POLICY_VIOLATION);
        // Not tracked - a subsequent broadcast must never touch it.
        handler.broadcast("{}");
        verify(session, never()).sendMessage(any());
    }

    @Test
    void connectThenSendToUser_deliversToThatSessionOnly() throws Exception {
        WebSocketSession mine = fakeSession("farmer@example.com");
        WebSocketSession someoneElses = fakeSession("other@example.com");

        handler.afterConnectionEstablished(mine);
        handler.afterConnectionEstablished(someoneElses);

        handler.sendToUser("farmer@example.com", "{\"message\":\"hi\"}");

        verify(mine).sendMessage(new TextMessage("{\"message\":\"hi\"}"));
        verify(someoneElses, never()).sendMessage(any());
    }

    @Test
    void sendToUser_withNoConnectedSession_isANoOp() {
        // Nobody ever connected for this email - must not throw.
        handler.sendToUser("nobody@example.com", "{}");
    }

    @Test
    void multipleSessionsForOneEmail_bothReceiveSendToUser() throws Exception {
        WebSocketSession device1 = fakeSession("farmer@example.com");
        WebSocketSession device2 = fakeSession("farmer@example.com");

        handler.afterConnectionEstablished(device1);
        handler.afterConnectionEstablished(device2);

        handler.sendToUser("farmer@example.com", "payload");

        verify(device1).sendMessage(new TextMessage("payload"));
        verify(device2).sendMessage(new TextMessage("payload"));
    }

    @Test
    void disconnect_removesTheSession_soItNoLongerReceivesPushes() throws Exception {
        WebSocketSession session = fakeSession("farmer@example.com");
        handler.afterConnectionEstablished(session);

        handler.afterConnectionClosed(session, CloseStatus.NORMAL);

        handler.sendToUser("farmer@example.com", "payload");
        verify(session, never()).sendMessage(any());
    }

    @Test
    void disconnect_oneOfMultipleSessionsForSameEmail_leavesTheOtherTracked() throws Exception {
        WebSocketSession device1 = fakeSession("farmer@example.com");
        WebSocketSession device2 = fakeSession("farmer@example.com");
        handler.afterConnectionEstablished(device1);
        handler.afterConnectionEstablished(device2);

        handler.afterConnectionClosed(device1, CloseStatus.NORMAL);

        handler.sendToUser("farmer@example.com", "payload");
        verify(device1, never()).sendMessage(any());
        verify(device2).sendMessage(new TextMessage("payload"));
    }

    @Test
    void disconnect_withNoEmailAttribute_isANoOp_doesNotThrow() {
        WebSocketSession session = fakeSession(null);
        // Never went through afterConnectionEstablished - simulates a close
        // event arriving without a tracked entry; must not throw (e.g. NPE
        // on a missing map entry).
        handler.afterConnectionClosed(session, CloseStatus.NORMAL);
    }

    @Test
    void broadcast_deliversToEveryConnectedSession_acrossDifferentEmails() throws Exception {
        WebSocketSession farmer1 = fakeSession("farmer1@example.com");
        WebSocketSession farmer2 = fakeSession("farmer2@example.com");
        handler.afterConnectionEstablished(farmer1);
        handler.afterConnectionEstablished(farmer2);

        handler.broadcast("news update");

        verify(farmer1).sendMessage(new TextMessage("news update"));
        verify(farmer2).sendMessage(new TextMessage("news update"));
    }

    @Test
    void sendSafely_skipsAClosedSession_withoutThrowing() throws Exception {
        WebSocketSession session = fakeSession("farmer@example.com");
        when(session.isOpen()).thenReturn(false);
        handler.afterConnectionEstablished(session);

        handler.sendToUser("farmer@example.com", "payload");

        verify(session, never()).sendMessage(any());
    }

    @Test
    void sendSafely_swallowsIOExceptionFromASingleSession_withoutPropagating() throws Exception {
        WebSocketSession broken = fakeSession("farmer@example.com");
        doThrow(new java.io.IOException("boom")).when(broken).sendMessage(any());
        handler.afterConnectionEstablished(broken);

        // Must not throw out of sendToUser even though the underlying
        // session.sendMessage fails.
        handler.sendToUser("farmer@example.com", "payload");

        verify(broken).sendMessage(eq(new TextMessage("payload")));
    }
}
