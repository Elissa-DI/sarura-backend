package com.sarura.notifcation_service.websocket;

import com.sarura.notifcation_service.user.UserClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * Authenticates the WebSocket handshake before the connection is accepted -
 * a native RN WebSocket can't reliably set a custom Authorization header
 * across platforms, so the JWT is passed as a `?token=` query param instead
 * (the common workaround for this exact RN limitation) and reconstructed
 * into a normal "Bearer <token>" value here, then resolved through the
 * SAME UserClient.getCurrentUserEmail(...) call every REST endpoint in this
 * service already uses - no new JWT-parsing logic, no new secret to manage,
 * consistent with this service's existing "no independent auth, forward to
 * user-management" posture.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationHandshakeInterceptor implements HandshakeInterceptor {

    private final UserClient userClient;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                    WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI())
                .build()
                .getQueryParams()
                .getFirst("token");

        if (token == null || token.isBlank()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        try {
            String email = userClient.getCurrentUserEmail("Bearer " + token);
            attributes.put(NotificationWebSocketHandler.EMAIL_ATTRIBUTE, email);
            return true;
        } catch (Exception e) {
            log.warn("WebSocket handshake rejected - could not resolve caller identity: {}", e.getMessage());
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                WebSocketHandler wsHandler, Exception exception) {
        // No-op - nothing to clean up here, session lifecycle is handled by
        // NotificationWebSocketHandler's afterConnectionEstablished/Closed.
    }
}
