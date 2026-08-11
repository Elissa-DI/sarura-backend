package com.sarura.user_management.entities;


import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * An opaque (non-JWT), long-lived, DB-persisted refresh token issued alongside the
 * short-lived (24h) access-token JWT on login. Used by POST /api/v1/auth/refresh to
 * mint a new access token without forcing the user to log in again. Deliberately NOT
 * rotated on every refresh (see AuthService.refreshAccessToken) - it's a real
 * improvement over the previous "no refresh token at all" state, while keeping the
 * refresh response contract simple ({access_token} only) and avoiding having to thread
 * a freshly-rotated refresh token back through the mobile client on every refresh call.
 * Explicitly revocable: AuthService.logoutUser sets revoked=true on all of the caller's
 * active refresh tokens at logout time, alongside blacklisting the access token itself.
 */
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Getter
@Setter
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "token", nullable = false, unique = true, length = 512)
    private String token;

    @Column(name = "user_email", nullable = false)
    private String userEmail;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Builder.Default
    @Column(name = "revoked", nullable = false)
    private boolean revoked = false;
}
