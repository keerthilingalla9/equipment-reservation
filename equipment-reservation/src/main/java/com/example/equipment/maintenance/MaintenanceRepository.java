package com.example.equipment.maintenance;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MaintenanceRepository
        extends JpaRepository<MaintenanceWindow, UUID> {

    List<MaintenanceWindow> findByEquipmentInstanceId(
            UUID equipmentInstanceId);

    List<MaintenanceWindow> findByEquipmentInstanceIdAndStatus(
            UUID equipmentInstanceId,
            MaintenanceStatus status);

    boolean existsByEquipmentInstanceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID equipmentInstanceId,
            MaintenanceStatus status,
            Instant requestedEnd,
            Instant requestedStart);
    List<MaintenanceWindow> findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            List<UUID> equipmentInstanceIds,
            MaintenanceStatus status,
            Instant requestedEnd,
            Instant requestedStart);
}