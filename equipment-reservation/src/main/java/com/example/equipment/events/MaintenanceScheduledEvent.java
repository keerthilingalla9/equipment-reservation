package com.example.equipment.events;

import java.time.Instant;
import java.util.UUID;

public record MaintenanceScheduledEvent(
        UUID maintenanceId,
        UUID equipmentId,
        UUID poolId,
        Instant startTime,
        Instant endTime
) {}
