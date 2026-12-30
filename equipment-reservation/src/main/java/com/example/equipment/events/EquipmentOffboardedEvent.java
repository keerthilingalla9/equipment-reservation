package com.example.equipment.events;

import java.time.Instant;
import java.util.UUID;

public record EquipmentOffboardedEvent(
        UUID equipmentId,
        UUID poolId,
        Instant offboardedAt

) {}