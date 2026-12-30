package com.example.equipment.maintenance;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.events.MaintenanceScheduledEvent;
import com.example.equipment.exception.ResourceNotFoundException;
import com.example.equipment.inventory.EquipmentInstance;
import com.example.equipment.inventory.EquipmentInstanceRepository;
import com.example.equipment.inventory.EquipmentStatus;
import com.example.equipment.maintenance.dto.CreateMaintenanceRequest;
import com.example.equipment.maintenance.dto.MaintenanceResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MaintenanceService {

    private final MaintenanceRepository maintenanceRepository;
    private final EquipmentInstanceRepository equipmentRepository;
    private final ApplicationEventPublisher eventPublisher;

    // Schedule maintenance for an equipment instance
    @Transactional
    public MaintenanceResponse scheduleMaintenance(UUID equipmentId, UUID managerId, CreateMaintenanceRequest request) {

        // Validate dates
        if (request.startTime() == null || request.endTime() == null
                || !request.endTime().isAfter(request.startTime())) {

            throw new IllegalArgumentException("End time must be after start time");
        }

        // Check equipment exists
        EquipmentInstance equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found"));

        // Check equipment is active
        if (equipment.getStatus() != EquipmentStatus.ACTIVE) {
            throw new IllegalStateException("Cannot schedule maintenance for inactive equipment");
        }

        // Check overlapping maintenance
        boolean overlapping = maintenanceRepository
                .existsByEquipmentInstanceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(equipmentId,
                        MaintenanceStatus.SCHEDULED, request.endTime(), request.startTime());

        if (overlapping) {
            throw new IllegalStateException("Overlapping maintenance already exists");
        }

        // Create maintenance
        MaintenanceWindow maintenance = MaintenanceWindow.builder().equipmentInstanceId(equipmentId)
                .startTime(request.startTime()).endTime(request.endTime()).reason(request.reason()).createdBy(managerId)
                .status(MaintenanceStatus.SCHEDULED).build();

        MaintenanceWindow saved = maintenanceRepository.save(maintenance);

        // Publish event for asynchronous processing
        eventPublisher.publishEvent(new MaintenanceScheduledEvent(saved.getId(), equipment.getId(),
                equipment.getPoolId(), saved.getStartTime(), saved.getEndTime()));

        return toResponse(saved);
    }

    // Cancel maintenance
    @Transactional
    public void cancelMaintenance(UUID maintenanceId) {

        MaintenanceWindow maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance not found"));

        if (maintenance.getStatus() == MaintenanceStatus.CANCELLED) {

            throw new IllegalStateException("Maintenance is already cancelled");
        }

        maintenance.setStatus(MaintenanceStatus.CANCELLED);
    }

    // Get maintenance for an equipment instance
    @Transactional(readOnly = true)
    public List<MaintenanceResponse> getEquipmentMaintenance(UUID equipmentId) {

        if (!equipmentRepository.existsById(equipmentId)) {
            throw new ResourceNotFoundException("Equipment not found");
        }

        return maintenanceRepository.findByEquipmentInstanceId(equipmentId).stream().map(this::toResponse).toList();
    }

    // Convert entity to response
    private MaintenanceResponse toResponse(MaintenanceWindow maintenance) {

        return new MaintenanceResponse(maintenance.getId(), maintenance.getEquipmentInstanceId(),
                maintenance.getStartTime(), maintenance.getEndTime(), maintenance.getReason(), maintenance.getStatus(),
                maintenance.getCreatedBy(), maintenance.getCreatedAt());
    }
}
