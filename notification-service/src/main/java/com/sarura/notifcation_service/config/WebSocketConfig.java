package com.sarura.notifcation_service.config;

import com.sarura.notifcation_service.websocket.NotificationHandshakeInterceptor;
import com.sarura.notifcation_service.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final NotificationWebSocketHandler notificationWebSocketHandler;
    private final NotificationHandshakeInterceptor notificationHandshakeInterceptor;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Wide-open origins, matching the gateway's existing CORS posture
        // (allowedOrigins: "*" in api-gateway.yml) - this service has no
        // browser-facing UI of its own to protect against CSRF-style abuse,
        // and the handshake interceptor already gates every connection on a
        // valid token regardless of origin.
        registry.addHandler(notificationWebSocketHandler, "/ws/notifications")
                .addInterceptors(notificationHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
