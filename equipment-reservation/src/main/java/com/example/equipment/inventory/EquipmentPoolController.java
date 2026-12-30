package com.example.equipment.inventory;

import java.util.List;
import java.util.UUID;

import com.example.equipment.inventory.dto.CreateEquipmentPoolRequest;
import com.example.equipment.inventory.dto.EquipmentPoolResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EquipmentPoolController {

    private final EquipmentPoolService poolService;

    // Users and managers can browse active pools.
    @GetMapping("/equipment-pools")
    @PreAuthorize("hasAnyRole('USER', 'MANAGER')")
    public List<EquipmentPoolResponse> getAvailablePools() {

        return poolService.getAvailablePools();
    }

    // Only managers can create pools.
    @PostMapping("/manager/equipment-pools")
    @PreAuthorize("hasRole('MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentPoolResponse createPool(@Valid @RequestBody CreateEquipmentPoolRequest request) {

        return poolService.createPool(request);
    }

    // Only managers can offboard pools.
    @DeleteMapping("/manager/equipment-pools/{poolId}")
    @PreAuthorize("hasRole('MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void offboardPool(@PathVariable UUID poolId) {

        poolService.offboardPool(poolId);
    }
}
