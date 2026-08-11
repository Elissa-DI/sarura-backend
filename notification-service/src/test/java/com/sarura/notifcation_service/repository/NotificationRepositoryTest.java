package com.sarura.notifcation_service.repository;

import com.sarura.notifcation_service.entities.Notification;
import com.sarura.notifcation_service.entities.NotificationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression coverage for a real bug fixed this session:
 * NotificationRepository used to be declared
 * `JpaRepository<Notification, String>` even though Notification's actual
 * `@Id` is a UUID. JPA's EntityManager.find(Class, Object) validates the id
 * argument's runtime type against the entity's real primary-key type, so
 * findById/deleteById would throw IllegalArgumentException
 * ("wrong type for class Notification. Expected: UUID, got: String") the
 * moment either was exercised with a real UUID - which is exactly what
 * NotificationService does (it now parses the incoming path-variable String
 * into a UUID before calling either repository method). These tests call
 * both against a real (embedded H2) JPA provider to prove that mismatch
 * cannot regress silently.
 */
@DataJpaTest
class NotificationRepositoryTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void findById_withRealUuid_doesNotThrowAndReturnsTheSavedRow() {
        Notification saved = notificationRepository.save(Notification.builder()
                .type(NotificationType.ALERT)
                .message("Late blight detected")
                .timestamp(LocalDateTime.now())
                .recipientEmail("farmer@example.com")
                .build());

        // This is the exact call shape that would have thrown
        // IllegalArgumentException against the old <Notification, String> repo.
        Optional<Notification> found = notificationRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getMessage()).isEqualTo("Late blight detected");
    }

    @Test
    void deleteById_withRealUuid_doesNotThrowAndActuallyRemovesTheRow() {
        Notification saved = notificationRepository.save(Notification.builder()
                .type(NotificationType.ALERT)
                .message("To be deleted")
                .timestamp(LocalDateTime.now())
                .recipientEmail("farmer@example.com")
                .build());
        UUID id = saved.getId();

        notificationRepository.deleteById(id);

        assertThat(notificationRepository.findById(id)).isEmpty();
    }

    @Test
    void findById_withUnknownUuid_returnsEmptyRatherThanThrowing() {
        Optional<Notification> found = notificationRepository.findById(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void findByRecipientEmailIsNullOrRecipientEmail_returnsBroadcastAndOwnNotifications_orderedNewestFirst() {
        LocalDateTime now = LocalDateTime.now();

        Notification broadcast = notificationRepository.save(Notification.builder()
                .type(NotificationType.NEWS)
                .message("Broadcast news")
                .timestamp(now.minusMinutes(10))
                .recipientEmail(null)
                .build());

        Notification own = notificationRepository.save(Notification.builder()
                .type(NotificationType.ALERT)
                .message("My own alert")
                .timestamp(now)
                .recipientEmail("farmer@example.com")
                .build());

        notificationRepository.save(Notification.builder()
                .type(NotificationType.ALERT)
                .message("Someone else's alert")
                .timestamp(now.minusMinutes(5))
                .recipientEmail("someone-else@example.com")
                .build());

        List<Notification> results = notificationRepository
                .findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc("farmer@example.com");

        assertThat(results).extracting(Notification::getId)
                .containsExactly(own.getId(), broadcast.getId());
    }
}
