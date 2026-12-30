package com.example.equipment.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock NotificationRepository repository;
    @InjectMocks NotificationService service;

    @Test
    void createsNotificationWhenEventHasNotBeenProcessed() {
        UUID userId = UUID.randomUUID(), reservationId = UUID.randomUUID(), eventId = UUID.randomUUID();
        when(repository.existsByReservationIdAndEventId(reservationId, eventId)).thenReturn(false);

        service.createNotification(userId, reservationId, eventId, "MAINTENANCE_SCHEDULED", "Affected");

        verify(repository).save(argThat(n -> userId.equals(n.getUserId())
                && reservationId.equals(n.getReservationId())
                && eventId.equals(n.getEventId())));
    }

    @Test
    void doesNotCreateDuplicateNotificationForSameReservationAndEvent() {
        UUID reservationId = UUID.randomUUID(), eventId = UUID.randomUUID();
        when(repository.existsByReservationIdAndEventId(reservationId, eventId)).thenReturn(true);

        service.createNotification(UUID.randomUUID(), reservationId, eventId, "TYPE", "Message");

        verify(repository, never()).save(any());
    }

    @Test
    void unreadCountIsScopedToUser() {
        UUID userId = UUID.randomUUID();
        when(repository.countByUserIdAndReadAtIsNull(userId)).thenReturn(3L);
        assertEquals(3L, service.getUnreadCount(userId));
        verify(repository).countByUserIdAndReadAtIsNull(userId);
    }

    @Test
    void onlyOwnerCanMarkNotificationRead() {
        UUID notificationId = UUID.randomUUID(), userId = UUID.randomUUID();
        when(repository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.markAsRead(notificationId, userId));
    }

    @Test
    void markingOwnedNotificationReadSetsTimestampAndIsIdempotent() {
        UUID notificationId = UUID.randomUUID(), userId = UUID.randomUUID();
        Notification notification = Notification.builder().id(notificationId).userId(userId).build();
        when(repository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.of(notification));
        service.markAsRead(notificationId, userId);
        assertNotNull(notification.getReadAt());
        var readAt = notification.getReadAt();
        service.markAsRead(notificationId, userId);
        assertEquals(readAt, notification.getReadAt());
    }
}
