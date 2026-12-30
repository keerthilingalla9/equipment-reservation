package com.example.equipment.reservation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.events.EquipmentOffboardedEvent;
import com.example.equipment.events.EquipmentPoolOffboardedEvent;
import com.example.equipment.events.MaintenanceScheduledEvent;
import com.example.equipment.inventory.EquipmentInstance;
import com.example.equipment.inventory.EquipmentInstanceRepository;
import com.example.equipment.inventory.EquipmentStatus;
import com.example.equipment.maintenance.MaintenanceRepository;
import com.example.equipment.maintenance.MaintenanceWindow;
import com.example.equipment.maintenance.MaintenanceStatus;
import com.example.equipment.notification.NotificationService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationImpactService {

    private final ReservationRepository reservationRepository;
    private final EquipmentInstanceRepository equipmentRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final NotificationService notificationService;

    @Transactional
    public void assessImpact(UUID poolId, Instant start, Instant end, UUID eventId, String type, String message) {

        // Find overlapping confirmed reservations
        List<Reservation> reservations = reservationRepository.findOverlappingReservations(poolId,
                ReservationStatus.CONFIRMED, start, end);

        if (reservations.isEmpty()) {
            return;
        }

        // Find active equipment
        List<EquipmentInstance> equipment = equipmentRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE);

        List<UUID> equipmentIds = equipment.stream().map(EquipmentInstance::getId).toList();

        // Find scheduled maintenance
        List<MaintenanceWindow> maintenance = equipmentIds.isEmpty() ? List.of()
                : maintenanceRepository.findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        equipmentIds, MaintenanceStatus.SCHEDULED, end, start);

        // Collect time boundaries
        Set<Instant> boundaries = new TreeSet<>();

        boundaries.add(start);
        boundaries.add(end);

        for (Reservation r : reservations) {
            addBoundary(boundaries, r.getStartTime(), start, end);
            addBoundary(boundaries, r.getEndTime(), start, end);
        }

        for (MaintenanceWindow m : maintenance) {
            addBoundary(boundaries, m.getStartTime(), start, end);
            addBoundary(boundaries, m.getEndTime(), start, end);
        }

        List<Instant> points = new ArrayList<>(boundaries);

        // Earlier reservations get priority
        List<Reservation> ordered = reservations.stream()
                .sorted(Comparator.comparing(Reservation::getCreatedAt).thenComparing(Reservation::getId)).toList();

        Set<UUID> affected = new HashSet<>();

        // Check capacity in each time segment
        for (int i = 0; i < points.size() - 1; i++) {

            Instant point = points.get(i);

            long unavailable = maintenance.stream()
                    .filter(m -> !point.isBefore(m.getStartTime()) && point.isBefore(m.getEndTime()))
                    .map(MaintenanceWindow::getEquipmentInstanceId).distinct().count();

            int capacity = Math.max(0, equipment.size() - (int) unavailable);

            int allocated = 0;

            for (Reservation r : ordered) {

                boolean active = !point.isBefore(r.getStartTime()) && point.isBefore(r.getEndTime());

                if (!active) {
                    continue;
                }

                if (allocated + r.getQuantity() > capacity) {
                    affected.add(r.getId());
                } else {
                    allocated += r.getQuantity();
                }
            }
        }

        // Create notifications
        for (Reservation r : ordered) {

            if (affected.contains(r.getId())) {

                notificationService.createNotification(r.getUserId(), r.getId(), eventId, type, message);
            }
        }
    }

    public void assessMaintenanceImpact(MaintenanceScheduledEvent event) {

        assessImpact(event.poolId(), event.startTime(), event.endTime(), event.maintenanceId(), "MAINTENANCE_SCHEDULED",
                "Your reservation may be affected by scheduled maintenance.");
    }

    public void assessOffboardingImpact(EquipmentOffboardedEvent event) {

        Instant now = event.offboardedAt();

        List<Reservation> reservations = reservationRepository.findByPoolIdAndStatusAndEndTimeAfterOrderByCreatedAtAsc(
                event.poolId(), ReservationStatus.CONFIRMED, now);

        if (reservations.isEmpty()) {
            return;
        }

        Instant latestEnd = reservations.stream().map(Reservation::getEndTime).max(Instant::compareTo).orElse(now);

        assessImpact(event.poolId(), now, latestEnd, event.equipmentId(), "EQUIPMENT_OFFBOARDED",
                "Your reservation may be affected because equipment was removed from inventory.");
    }

    public void assessPoolOffboardingImpact(EquipmentPoolOffboardedEvent event) {

        List<Reservation> reservations = reservationRepository.findByPoolIdAndStatusAndEndTimeAfterOrderByCreatedAtAsc(
                event.poolId(), ReservationStatus.CONFIRMED, event.offboardedAt());

        for (Reservation reservation : reservations) {

            notificationService.createNotification(reservation.getUserId(), reservation.getId(), event.poolId(),
                    "EQUIPMENT_POOL_OFFBOARDED",
                    "Your reservation may be affected because its equipment pool has been offboarded.");
        }
    }

    private void addBoundary(Set<Instant> boundaries, Instant boundary, Instant start, Instant end) {

        if (boundary.isAfter(start) && boundary.isBefore(end)) {
            boundaries.add(boundary);
        }
    }
}
