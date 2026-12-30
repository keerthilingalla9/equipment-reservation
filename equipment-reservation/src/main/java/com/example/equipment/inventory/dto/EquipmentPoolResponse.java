package com.example.equipment.inventory.dto;

import java.util.UUID;

public record EquipmentPoolResponse(
        UUID id,
        String name,
        String description
) {}
