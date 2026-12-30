package com.example.equipment.maintenance.dto;

import java.time.Instant;
import java.util.UUID;

import com.example.equipment.maintenance.MaintenanceStatus;

public record MaintenanceResponse(
        UUID id,
        UUID equipmentInstanceId,
        Instant startTime,
        Instant endTime,
        String reason,
        MaintenanceStatus status,
        UUID createdBy,
        Instant createdAt
) {}
