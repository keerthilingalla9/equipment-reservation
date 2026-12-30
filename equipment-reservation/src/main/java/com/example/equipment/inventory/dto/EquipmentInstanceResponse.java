package com.example.equipment.inventory.dto;

import java.time.Instant;
import java.util.UUID;

import com.example.equipment.inventory.EquipmentStatus;

public record EquipmentInstanceResponse(
        UUID id,
        UUID poolId,
        String assetTag,
        EquipmentStatus status,
        Instant createdAt,
        Instant offboardedAt
) {}