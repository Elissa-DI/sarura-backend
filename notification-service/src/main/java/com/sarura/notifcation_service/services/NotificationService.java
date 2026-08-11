package com.sarura.notifcation_service.services;

import com.sarura.notifcation_service.repository.NotificationRepository;
import com.sarura.notifcation_service.entities.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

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
        Notification notification = findOwnedOrVisible(notificationId, requesterEmail, true);
        notificationRepository.deleteById(notification.getId());
    }

    // Marking read has no cross-user side effect the way delete would, so a
    // broadcast notification (recipientEmail == null) can be marked read by
    // any requester who can see it - only a per-user ALERT is ownership-checked.
    public Notification markAsRead(String notificationId, String requesterEmail) {
        Notification notification = findOwnedOrVisible(notificationId, requesterEmail, false);
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    public void markAllAsRead(String requesterEmail) {
        List<Notification> notifications = getNotifications(requesterEmail);
        notifications.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(notifications);
    }

    private Notification findOwnedOrVisible(String notificationId, String requesterEmail, boolean requireOwnership) {
        UUID id = parseId(notificationId);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Notification with id " + notificationId + " not found"));

        boolean isOwner = requesterEmail.equals(notification.getRecipientEmail());
        boolean isBroadcast = notification.getRecipientEmail() == null;

        if (requireOwnership ? !isOwner : (!isOwner && !isBroadcast)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You do not have permission to modify this notification");
        }
        return notification;
    }

    private UUID parseId(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid notification id");
        }
    }
}
