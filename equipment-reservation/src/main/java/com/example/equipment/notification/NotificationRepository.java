package com.example.equipment.notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    // Retrieve only the authenticated user's notifications
    List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId);

    // Retrieve a notification only if it belongs to the user
    Optional<Notification> findByIdAndUserId(UUID notificationId, UUID userId);

    // Check whether an event has already generated a notification
    boolean existsByReservationIdAndEventId(UUID reservationId, UUID eventId);

    // Count unread notifications belonging to a user
    long countByUserIdAndReadAtIsNull(UUID userId);
}
