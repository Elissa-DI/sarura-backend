package com.sarura.notifcation_service.entities;


import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;


@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
@Entity
public class Notification {


    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private NotificationType type;
    private String message;
    private LocalDateTime timestamp;

    /**
     * Null means broadcast (visible to every authenticated user, e.g. NEWS/SYSTEM).
     * Set means it belongs to one recipient (e.g. an ALERT from that farmer's own detection).
     */
    private String recipientEmail;

    /**
     * Read state - a plain boolean/no explicit initializer, since Java already
     * defaults a primitive boolean field to false on every construction path
     * (no-args constructor, and @Builder when .read(...) isn't called), so no
     * Lombok default-value interaction to worry about.
     *
     * KNOWN LIMITATION: this is a single flag on the row, not a per-user join
     * table, so for a broadcast notification (recipientEmail == null) marking
     * it read is shared across every viewer, not just the requester. Acceptable
     * today because nothing in this codebase actually publishes to the "news"
     * or "system" Kafka topics yet (see NotificationConsumer) - the only
     * notifications that exist in practice are ALERTs, which are already
     * inherently per-user via recipientEmail. If broadcast notifications start
     * being produced for real, this needs a proper NotificationRead(notificationId,
     * recipientEmail) join table instead.
     */
    private boolean read;

    /**
     * The id of whatever this notification is about, for deep-linking from the
     * mobile client - today only populated for ALERT notifications, set to the
     * originating DiseaseDetection's id (see NotificationConsumer, threaded
     * through from ai_detection_service's Kafka payload as "detection_id").
     * String rather than a numeric/UUID type since it's a loosely-coupled
     * cross-service reference (Django's auto-increment int PK) - no need to
     * couple this service to that type.
     */
    private String referenceId;

}
