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

}
