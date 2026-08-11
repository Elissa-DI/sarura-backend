package com.sarura.notifcation_service.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sarura.notifcation_service.repository.NotificationRepository;
import com.sarura.notifcation_service.entities.Notification;
import com.sarura.notifcation_service.entities.NotificationType;
import com.sarura.notifcation_service.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationConsumer {
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;
    private final NotificationWebSocketHandler notificationWebSocketHandler;

    // Pushes a just-saved notification over WebSocket to whoever should see it
    // live right now - broadcast (recipientEmail null) goes to every connected
    // session, per-user (ALERT) goes only to that farmer's own session(s). A
    // push failure (nobody connected, a session write error) never affects the
    // already-committed DB row - this is best-effort real-time delivery on top
    // of the durable GET /api/v1/notifications history, not a replacement for it.
    private void pushLive(Notification saved) {
        try {
            String payload = objectMapper.writeValueAsString(saved);
            if (saved.getRecipientEmail() != null) {
                notificationWebSocketHandler.sendToUser(saved.getRecipientEmail(), payload);
            } else {
                notificationWebSocketHandler.broadcast(payload);
            }
        } catch (Exception e) {
            log.warn("Could not push notification {} over WebSocket: {}", saved.getId(), e.getMessage());
        }
    }

    @KafkaListener(
            topics = "disease-detected",
            groupId = "notification-service-group"
    )
    public void consumeAIDetectionNotifications(
            @Payload String message,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("🔔 Received Kafka message from topic: {}, partition: {}, offset: {}",
                topic, partition, offset);
        log.info("📨 Message content: {}", message);

        try {
            JsonNode jsonNode = objectMapper.readTree(message);
            log.info("✅ Parsed JSON successfully");

            // Recipient - set by ai_detection_service when it publishes this event
            String farmerEmail = jsonNode.path("farmer_email").asText(null);

            // Extract disease information
            String detectedDisease = jsonNode.path("result").path("disease")
                    .path("suggestions").get(0).path("name").asText("Unknown Disease");
            double probability = jsonNode.path("result").path("disease")
                    .path("suggestions").get(0).path("probability").asDouble(0.0);
            String treatment = jsonNode.path("result").path("disease")
                    .path("suggestions").get(0).path("details").path("treatment").toString();
            String moreInfoUrl = jsonNode.path("result").path("disease")
                    .path("suggestions").get(0).path("details").path("url").asText("No URL available.");
            // The DiseaseDetection row's own id, threaded through from
            // ai_detection_service's Kafka payload (detection/views.py) - lets
            // the mobile app deep-link a tapped ALERT straight to that scan's
            // results via the existing GET /ai/detections/<id>/ endpoint.
            // "null"/blank if a payload predates this field - referenceId just
            // stays unset, tap-to-navigate degrades to a no-op for those.
            String detectionId = jsonNode.path("detection_id").asText(null);

            // Extract timestamp
            String dateTimeStr = jsonNode.path("input").path("datetime").asText();
            LocalDateTime timestamp;
            try {
                OffsetDateTime offsetDateTime = OffsetDateTime.parse(dateTimeStr);
                timestamp = offsetDateTime.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
            } catch (Exception e) {
                log.warn("Could not parse timestamp, using current time: {}", e.getMessage());
                timestamp = LocalDateTime.now();
            }

            // Create notification message
            String notificationMessage = String.format(
                    "Disease detected: %s (%.2f%% confidence). More info: %s",
                    detectedDisease, probability * 100, moreInfoUrl
            );

            log.info("💾 Saving notification: {}", notificationMessage);

            // Save the notification to the database
            Notification notification = Notification.builder()
                    .type(NotificationType.ALERT)
                    .message(notificationMessage)
                    .timestamp(timestamp)
                    .recipientEmail(farmerEmail)
                    .referenceId(detectionId)
                    .build();

            Notification saved = notificationRepository.save(notification);
            pushLive(saved);

            log.info("✅ Notification saved successfully for disease: {}", detectedDisease);

        } catch (Exception e) {
            log.error("❌ Error processing disease detection notification: {}", e.getMessage(), e);
            log.error("Failed message: {}", message);
        }
    }

    @KafkaListener(
            topics = "news",
            groupId = "notification-service-group"
    )
    public void consumeNewsNotifications(@Payload String message) {
        log.info("📰 Consuming News notification: {}", message);
        try {
            Notification saved = notificationRepository.save(
                    Notification.builder()
                            .type(NotificationType.NEWS)
                            .message(message)
                            .timestamp(LocalDateTime.now())
                            .build()
            );
            pushLive(saved);
            log.info("✅ News notification saved");
        } catch (Exception e) {
            log.error("❌ Error saving news notification: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "system",
            groupId = "notification-service-group"
    )
    public void consumeSystemNotifications(@Payload String message) {
        log.info("⚙️ Consuming System notification: {}", message);
        try {
            Notification saved = notificationRepository.save(
                    Notification.builder()
                            .type(NotificationType.SYSTEM)
                            .message(message)
                            .timestamp(LocalDateTime.now())
                            .build()
            );
            pushLive(saved);
            log.info("✅ System notification saved");
        } catch (Exception e) {
            log.error("❌ Error saving system notification: {}", e.getMessage(), e);
        }
    }
}