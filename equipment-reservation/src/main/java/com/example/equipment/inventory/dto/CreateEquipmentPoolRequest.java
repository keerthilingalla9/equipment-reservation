package com.example.equipment.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateEquipmentPoolRequest(

    @NotBlank(message = "Pool name is required")
    @Size(max = 100, message = "Pool name cannot exceed 100 characters")
    String name,

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    String description

) {}
