package com.example.equipment.reservation;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.inventory.EquipmentInstance;
import com.example.equipment.inventory.EquipmentInstanceRepository;
import com.example.equipment.inventory.EquipmentStatus;
import com.example.equipment.maintenance.MaintenanceRepository;
import com.example.equipment.maintenance.MaintenanceWindow;
import com.example.equipment.maintenance.MaintenanceStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final EquipmentInstanceRepository equipmentRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public int getAvailableQuantity(UUID poolId, Instant startTime, Instant endTime) {

        validateInterval(startTime, endTime);

        // 1. Retrieve active equipment instances.
        List<EquipmentInstance> equipment = equipmentRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE);

        if (equipment.isEmpty()) {
            return 0;
        }

        List<UUID> equipmentIds = equipment.stream().map(EquipmentInstance::getId).toList();

        int totalCapacity = equipment.size();

        // 2. Retrieve maintenance windows overlapping the interval.
        List<MaintenanceWindow> maintenanceWindows = maintenanceRepository
                .findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(equipmentIds,
                        MaintenanceStatus.SCHEDULED, endTime, startTime);

        // 3. Retrieve confirmed overlapping reservations.
        List<Reservation> reservations = reservationRepository.findOverlappingReservations(poolId,
                ReservationStatus.CONFIRMED, startTime, endTime);

        // 4. Collect all relevant time boundaries.
        Set<Instant> boundaries = new TreeSet<>();
        boundaries.add(startTime);

        maintenanceWindows.forEach(window -> {
            addBoundary(boundaries, window.getStartTime(), startTime, endTime);
            addBoundary(boundaries, window.getEndTime(), startTime, endTime);
        });

        reservations.forEach(reservation -> {
            addBoundary(boundaries, reservation.getStartTime(), startTime, endTime);
            addBoundary(boundaries, reservation.getEndTime(), startTime, endTime);
        });

        // 5. Find the minimum available capacity
        // across every segment of the requested interval.
        int minimumAvailable = totalCapacity;

        for (Instant point : boundaries) {

            long unavailableEquipment = maintenanceWindows.stream()
                    .filter(window -> !point.isBefore(window.getStartTime()) && point.isBefore(window.getEndTime()))
                    .map(MaintenanceWindow::getEquipmentInstanceId).distinct().count();

            int reservedQuantity = reservations.stream()
                    .filter(reservation -> !point.isBefore(reservation.getStartTime())
                            && point.isBefore(reservation.getEndTime()))
                    .mapToInt(Reservation::getQuantity).sum();

            int available = totalCapacity - (int) unavailableEquipment - reservedQuantity;

            minimumAvailable = Math.min(minimumAvailable, available);
        }

        return Math.max(0, minimumAvailable);
    }

    private void addBoundary(Set<Instant> boundaries, Instant boundary, Instant requestedStart, Instant requestedEnd) {

        if (boundary.isAfter(requestedStart) && boundary.isBefore(requestedEnd)) {
            boundaries.add(boundary);
        }
    }

    private void validateInterval(Instant startTime, Instant endTime) {

        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
    }
}
