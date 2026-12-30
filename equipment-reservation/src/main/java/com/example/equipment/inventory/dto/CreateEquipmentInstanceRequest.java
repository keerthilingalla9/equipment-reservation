package com.example.equipment.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateEquipmentInstanceRequest(

        @NotBlank
        @Size(max = 100)
        String assetTag

) {}