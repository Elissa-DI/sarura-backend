package com.sarura.marketservice.messaging.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Deliberately just email/fullName/id, not the full user-management User
// entity - this is a lightweight "who am I talking to" summary for the
// conversation list, not a profile view.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParticipantInfo {
    private String id;
    private String email;
    private String fullName;
}
