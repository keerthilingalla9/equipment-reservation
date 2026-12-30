package com.example.equipment.notification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.notification.dto.NotificationResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public void createNotification(UUID userId, UUID reservationId, UUID eventId, String type, String message) {

        if (notificationRepository.existsByReservationIdAndEventId(reservationId, eventId)) {
            return;
        }

        Notification notification = Notification.builder().userId(userId).reservationId(reservationId).eventId(eventId)
                .type(type).message(message).build();

        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(UUID userId) {

        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {

        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markAsRead(UUID notificationId, UUID userId) {

        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));

        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
        }
    }

    private NotificationResponse toResponse(Notification notification) {

        return new NotificationResponse(notification.getId(), notification.getReservationId(), notification.getType(),
                notification.getMessage(), notification.getCreatedAt(), notification.getReadAt());
    }
}
