package com.sarura.user_management.entities;


import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DB-backed replacement for JwtService's old in-memory `HashSet` token-invalidation
 * blacklist (logged-out access tokens) - that in-memory version didn't survive a
 * service restart and wasn't shared across multiple instances of this service. Stores
 * the access token's own expiry (`expiresAt`, copied from the JWT's `exp` claim at
 * blacklist time) purely so a scheduled cleanup job (see tasks/DeleteExpiredBlacklistedTokens)
 * knows when it's safe to purge a row - once a token's natural expiry has passed it no
 * longer needs to be blacklisted, since JwtService.isValid already rejects expired
 * tokens on its own.
 */
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Getter
@Setter
@Table(name = "blacklisted_token")
public class BlacklistedToken {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "token", nullable = false, unique = true, columnDefinition = "TEXT")
    private String token;

    @Column(name = "blacklisted_at", nullable = false)
    private LocalDateTime blacklistedAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
