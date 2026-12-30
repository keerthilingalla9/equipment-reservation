package com.example.equipment.events;

import java.time.Instant;
import java.util.UUID;

public record EquipmentPoolOffboardedEvent(
        UUID poolId,
        Instant offboardedAt
) {}
