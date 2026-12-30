package com.example.equipment.inventory;

import java.util.List;
import java.util.UUID;

import com.example.equipment.inventory.dto.CreateEquipmentInstanceRequest;
import com.example.equipment.inventory.dto.EquipmentInstanceResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class EquipmentInstanceController {

    private final EquipmentInstanceService equipmentService;

    public EquipmentInstanceController(EquipmentInstanceService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @PostMapping("/manager/equipment-pools/{poolId}/equipment")
    @PreAuthorize("hasRole('MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentInstanceResponse addEquipment(@PathVariable UUID poolId,
            @Valid @RequestBody CreateEquipmentInstanceRequest request) {

        return equipmentService.addEquipment(poolId, request);
    }

    @GetMapping("/equipment-pools/{poolId}/equipment")
    @PreAuthorize("hasAnyRole('USER', 'MANAGER')")
    public List<EquipmentInstanceResponse> getEquipment(@PathVariable UUID poolId) {

        return equipmentService.getEquipment(poolId);
    }

    @DeleteMapping("/manager/equipment/{equipmentId}")
    @PreAuthorize("hasRole('MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void offboardEquipment(@PathVariable UUID equipmentId) {

        equipmentService.offboardEquipment(equipmentId);
    }
}
