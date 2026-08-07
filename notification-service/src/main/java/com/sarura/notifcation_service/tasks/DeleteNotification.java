package com.sarura.notifcation_service.tasks;

import com.sarura.notifcation_service.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DeleteNotification {
    private final NotificationRepository notificationRepository;

    @Scheduled(cron = "0 0 */6 * * *") // Runs every 6 hours
    private void deleteNotification() {
        LocalDateTime threeDaysAgo = LocalDateTime.now().minusDays(3);
        notificationRepository.deleteByTimestampBefore(threeDaysAgo);
        System.out.println("Deleted notifications older than 3 days.");
    }
}
