package com.sarura.notifcation_service.repository;

import com.sarura.notifcation_service.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification,String> {

    void deleteByTimestampBefore(LocalDateTime timestamp);

    List<Notification> findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc(String recipientEmail);
}
