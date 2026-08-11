package com.sarura.notifcation_service.repository;

import com.sarura.notifcation_service.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

// Was `JpaRepository<Notification, String>` despite the entity's real @Id
// being a UUID - JPA's EntityManager.find(Class, Object) requires the id
// argument to match the actual primary-key type, so findById(String)/
// deleteById(String) (used by NotificationService.deleteNotification) would
// throw IllegalArgumentException ("wrong type for class Notification.
// Expected: UUID, got: String") the moment either was actually exercised.
// Fixed to <Notification, UUID> - callers now parse the incoming path
// variable String into a UUID first (see NotificationService).
@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    void deleteByTimestampBefore(LocalDateTime timestamp);

    List<Notification> findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc(String recipientEmail);
}
