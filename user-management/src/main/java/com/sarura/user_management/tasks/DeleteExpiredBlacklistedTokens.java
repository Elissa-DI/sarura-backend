package com.sarura.user_management.tasks;

import com.sarura.user_management.repository.BlacklistedTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

// Same "@Scheduled cron, delete old rows" shape as notification-service's
// tasks/DeleteNotification.java - purges blacklisted (logged-out) access tokens once
// their own expiry has passed, since JwtService.isValid already rejects a token purely
// for being expired regardless of whether it's still in this table.
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteExpiredBlacklistedTokens {

    private final BlacklistedTokenRepository blacklistedTokenRepository;

    @Scheduled(cron = "0 0 */6 * * *") // Runs every 6 hours
    private void deleteExpiredBlacklistedTokens() {
        LocalDateTime now = LocalDateTime.now();
        blacklistedTokenRepository.deleteByExpiresAtBefore(now);
        log.info("Purged blacklisted tokens with expires_at before {}.", now);
    }
}
