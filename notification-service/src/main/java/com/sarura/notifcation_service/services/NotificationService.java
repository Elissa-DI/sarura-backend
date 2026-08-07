package com.sarura.notifcation_service.services;

import com.sarura.notifcation_service.repository.NotificationRepository;
import com.sarura.notifcation_service.entities.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /*
    * Returns broadcast notifications (recipientEmail == null, e.g. NEWS/SYSTEM)
    * plus notifications addressed to this specific user (e.g. their own ALERTs).
    * */

    public List<Notification> getNotifications(String requesterEmail){
        return notificationRepository.findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc(requesterEmail);
    }

    /*
    * Deletes a notification, but only if it belongs to the requester - broadcast
    * notifications (recipientEmail == null) can't be deleted through this endpoint
    * since that would remove them for every user.
    * */
    public void deleteNotification(String notificationId, String requesterEmail){
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Notification with id " + notificationId + " not found"));

        if (!requesterEmail.equals(notification.getRecipientEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You do not have permission to delete this notification");
        }

        notificationRepository.deleteById(notificationId);
    }
}
