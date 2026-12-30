package com.example.equipment.maintenance;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.equipment.maintenance.dto.CreateMaintenanceRequest;
import com.example.equipment.maintenance.dto.MaintenanceResponse;
import com.example.equipment.user.UserRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    private final UserRepository userRepository;

    // Manager schedules maintenance
    @PostMapping("/equipment/{equipmentId}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    public MaintenanceResponse scheduleMaintenance(@PathVariable UUID equipmentId,
            @Valid @RequestBody CreateMaintenanceRequest request, Authentication authentication) {

        UUID managerId = getAuthenticatedUserId(authentication);

        return maintenanceService.scheduleMaintenance(equipmentId, managerId, request);
    }

    // Manager views equipment maintenance
    @GetMapping("/equipment/{equipmentId}/maintenance")
    @PreAuthorize("hasRole('MANAGER')")
    public List<MaintenanceResponse> getEquipmentMaintenance(@PathVariable UUID equipmentId) {

        return maintenanceService.getEquipmentMaintenance(equipmentId);
    }

    // Manager cancels maintenance
    @DeleteMapping("/maintenance/{maintenanceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('MANAGER')")
    public void cancelMaintenance(@PathVariable UUID maintenanceId) {

        maintenanceService.cancelMaintenance(maintenanceId);
    }

    private UUID getAuthenticatedUserId(Authentication authentication) {

        return userRepository.findByUsername(authentication.getName()).map(user -> user.getId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
    }
}
