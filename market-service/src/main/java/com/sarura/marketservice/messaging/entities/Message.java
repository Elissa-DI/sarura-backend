package com.sarura.marketservice.messaging.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID conversationId;

    private String senderEmail;

    @Column(columnDefinition = "TEXT")
    private String body;

    private LocalDateTime sentAt;

    // NOTE: named exactly "read" per spec. notification-service hit a real
    // Hibernate ddl-auto:update quirk this session where a boolean column
    // named "read" was silently NOT added on schema update even though
    // Postgres itself has no problem with the column name manually - see
    // sarura-backend/CLAUDE.md's 2026-08-11 entry. If GET/PATCH endpoints
    // here 500 with "column read does not exist" after first boot, the
    // fix that worked there was:
    //   ALTER TABLE messages ADD COLUMN read boolean NOT NULL DEFAULT false;
    private boolean read;
}
