package com.example.equipment.maintenance.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateMaintenanceRequest(

        @NotNull
        Instant startTime,

        @NotNull
        Instant endTime,

        @Size(max = 500)
        String reason

) {}