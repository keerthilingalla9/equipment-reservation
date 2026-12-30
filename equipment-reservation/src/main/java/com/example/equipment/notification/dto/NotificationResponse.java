package com.example.equipment.notification.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID reservationId,
        String type,
        String message,
        Instant createdAt,
        Instant readAt
) {}
