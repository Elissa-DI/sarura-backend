package com.sarura.notifcation_service.services;

import com.sarura.notifcation_service.entities.Notification;
import com.sarura.notifcation_service.entities.NotificationType;
import com.sarura.notifcation_service.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    private static final String OWNER_EMAIL = "farmer@example.com";
    private static final String OTHER_EMAIL = "someone-else@example.com";

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository);
    }

    private Notification broadcastNotification() {
        return Notification.builder()
                .id(UUID.randomUUID())
                .type(NotificationType.NEWS)
                .message("broadcast")
                .timestamp(LocalDateTime.now())
                .recipientEmail(null)
                .read(false)
                .build();
    }

    private Notification ownedNotification(String owner) {
        return Notification.builder()
                .id(UUID.randomUUID())
                .type(NotificationType.ALERT)
                .message("owned")
                .timestamp(LocalDateTime.now())
                .recipientEmail(owner)
                .read(false)
                .build();
    }

    // --- getNotifications ---------------------------------------------

    @Test
    void getNotifications_delegatesToBroadcastOrOwnQuery() {
        Notification broadcast = broadcastNotification();
        Notification own = ownedNotification(OWNER_EMAIL);
        when(notificationRepository.findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc(OWNER_EMAIL))
                .thenReturn(List.of(own, broadcast));

        List<Notification> result = notificationService.getNotifications(OWNER_EMAIL);

        assertThat(result).containsExactly(own, broadcast);
        verify(notificationRepository).findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc(OWNER_EMAIL);
    }

    // --- markAsRead: broadcast-vs-per-user permission distinction ------

    @Test
    void markAsRead_ownAlertNotification_byOwner_succeeds() {
        Notification own = ownedNotification(OWNER_EMAIL);
        when(notificationRepository.findById(own.getId())).thenReturn(Optional.of(own));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Notification result = notificationService.markAsRead(own.getId().toString(), OWNER_EMAIL);

        assertThat(result.isRead()).isTrue();
        verify(notificationRepository).save(own);
    }

    @Test
    void markAsRead_perUserAlertNotification_byNonOwner_isForbidden() {
        Notification own = ownedNotification(OWNER_EMAIL);
        when(notificationRepository.findById(own.getId())).thenReturn(Optional.of(own));

        assertThatThrownBy(() -> notificationService.markAsRead(own.getId().toString(), OTHER_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAsRead_broadcastNotification_canBeMarkedReadByAnyRequester() {
        Notification broadcast = broadcastNotification();
        when(notificationRepository.findById(broadcast.getId())).thenReturn(Optional.of(broadcast));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        // Neither OWNER_EMAIL nor OTHER_EMAIL "owns" a broadcast notification
        // (recipientEmail == null), but marking read has no cross-user side
        // effect the way delete would, so any requester who can see it may
        // mark it read.
        Notification result = notificationService.markAsRead(broadcast.getId().toString(), OTHER_EMAIL);

        assertThat(result.isRead()).isTrue();
        verify(notificationRepository).save(broadcast);
    }

    @Test
    void markAsRead_unknownId_throwsNotFound() {
        UUID id = UUID.randomUUID();
        when(notificationRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(id.toString(), OWNER_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void markAsRead_malformedId_throwsBadRequest() {
        assertThatThrownBy(() -> notificationService.markAsRead("not-a-uuid", OWNER_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(notificationRepository);
    }

    // --- markAllAsRead ---------------------------------------------------

    @Test
    void markAllAsRead_marksEveryVisibleNotificationRead_andSavesAll() {
        Notification broadcast = broadcastNotification();
        Notification own = ownedNotification(OWNER_EMAIL);
        when(notificationRepository.findByRecipientEmailIsNullOrRecipientEmailOrderByTimestampDesc(OWNER_EMAIL))
                .thenReturn(List.of(own, broadcast));

        notificationService.markAllAsRead(OWNER_EMAIL);

        assertThat(own.isRead()).isTrue();
        assertThat(broadcast.isRead()).isTrue();

        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).containsExactlyInAnyOrder(own, broadcast);
    }

    // --- deleteNotification: ownership check + broadcast can never be deleted ---

    @Test
    void deleteNotification_ownAlertNotification_byOwner_deletesIt() {
        Notification own = ownedNotification(OWNER_EMAIL);
        when(notificationRepository.findById(own.getId())).thenReturn(Optional.of(own));

        notificationService.deleteNotification(own.getId().toString(), OWNER_EMAIL);

        verify(notificationRepository).deleteById(own.getId());
    }

    @Test
    void deleteNotification_perUserAlertNotification_byNonOwner_isForbidden_andNotDeleted() {
        Notification own = ownedNotification(OWNER_EMAIL);
        when(notificationRepository.findById(own.getId())).thenReturn(Optional.of(own));

        assertThatThrownBy(() -> notificationService.deleteNotification(own.getId().toString(), OTHER_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        verify(notificationRepository, never()).deleteById(any());
    }

    @Test
    void deleteNotification_broadcastNotification_canNeverBeDeleted_evenByARequesterWhoCanSeeIt() {
        // recipientEmail == null never equals any real requester email, so
        // deleteNotification's requireOwnership=true check always fails for
        // a broadcast row - unlike markAsRead, there is no "or it's a
        // broadcast" escape hatch here, by design (deleting it would remove
        // it for every user, not just the requester).
        Notification broadcast = broadcastNotification();
        when(notificationRepository.findById(broadcast.getId())).thenReturn(Optional.of(broadcast));

        assertThatThrownBy(() -> notificationService.deleteNotification(broadcast.getId().toString(), OWNER_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        verify(notificationRepository, never()).deleteById(any());
    }

    @Test
    void deleteNotification_unknownId_throwsNotFound() {
        UUID id = UUID.randomUUID();
        when(notificationRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.deleteNotification(id.toString(), OWNER_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
