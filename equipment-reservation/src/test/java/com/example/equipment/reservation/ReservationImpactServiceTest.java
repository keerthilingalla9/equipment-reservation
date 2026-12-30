package com.example.equipment.reservation;

import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.equipment.inventory.EquipmentInstance;
import com.example.equipment.inventory.EquipmentInstanceRepository;
import com.example.equipment.inventory.EquipmentStatus;
import com.example.equipment.maintenance.MaintenanceRepository;
import com.example.equipment.maintenance.MaintenanceWindow;
import com.example.equipment.maintenance.MaintenanceStatus;
import com.example.equipment.notification.NotificationService;

@ExtendWith(MockitoExtension.class)
class ReservationImpactServiceTest {
    @Mock ReservationRepository reservationRepository;
    @Mock EquipmentInstanceRepository equipmentRepository;
    @Mock MaintenanceRepository maintenanceRepository;
    @Mock NotificationService notificationService;
    @InjectMocks ReservationImpactService service;

    @Test
    void notifiesOnlyReservationsThatCannotBeAllocatedAfterMaintenance() {
        UUID poolId = UUID.randomUUID();
        UUID e1 = UUID.randomUUID(), e2 = UUID.randomUUID();
        Instant start = Instant.parse("2026-06-01T10:00:00Z");
        Instant end = Instant.parse("2026-06-01T12:00:00Z");
        Reservation first = reservation(poolId, start, end, 1, start.minusSeconds(300));
        Reservation second = reservation(poolId, start, end, 1, start);
        when(reservationRepository.findOverlappingReservations(
                poolId, ReservationStatus.CONFIRMED, start, end))
                .thenReturn(List.of(first, second));
        when(equipmentRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE))
                .thenReturn(List.of(equipment(poolId, e1), equipment(poolId, e2)));
        when(maintenanceRepository
                .findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        List.of(e1, e2), MaintenanceStatus.SCHEDULED, end, start))
                .thenReturn(List.of(MaintenanceWindow.builder().equipmentInstanceId(e1)
                        .startTime(start).endTime(end).status(MaintenanceStatus.SCHEDULED).build()));

        UUID eventId = UUID.randomUUID();
        service.assessImpact(poolId, start, end, eventId, "MAINTENANCE_SCHEDULED", "At risk");

        verify(notificationService).createNotification(second.getUserId(), second.getId(),
                eventId, "MAINTENANCE_SCHEDULED", "At risk");
        verify(notificationService, never()).createNotification(first.getUserId(), first.getId(),
                eventId, "MAINTENANCE_SCHEDULED", "At risk");
    }

    @Test
    void exitsWithoutQueryingInventoryWhenNoReservationsOverlap() {
        UUID poolId = UUID.randomUUID();
        Instant start = Instant.parse("2026-06-01T10:00:00Z");
        Instant end = start.plusSeconds(3600);
        when(reservationRepository.findOverlappingReservations(
                poolId, ReservationStatus.CONFIRMED, start, end)).thenReturn(List.of());

        service.assessImpact(poolId, start, end, UUID.randomUUID(), "TYPE", "Message");

        verifyNoInteractions(equipmentRepository, maintenanceRepository, notificationService);
    }


    @Test
    void offboardingImpactNotifiesReservationBeyondRemainingCapacity() {
        UUID poolId = UUID.randomUUID();
        UUID e1 = UUID.randomUUID();
        Instant start = Instant.parse("2026-06-01T10:00:00Z");
        Instant end = Instant.parse("2026-06-01T12:00:00Z");
        Reservation first = reservation(poolId, start, end, 1, start.minusSeconds(60));
        Reservation second = reservation(poolId, start, end, 1, start);
        when(reservationRepository.findByPoolIdAndStatusAndEndTimeAfterOrderByCreatedAtAsc(
                eq(poolId), eq(ReservationStatus.CONFIRMED), eq(start)))
                .thenReturn(List.of(first, second));
        when(reservationRepository.findOverlappingReservations(
                eq(poolId), eq(ReservationStatus.CONFIRMED), eq(start), eq(end)))
                .thenReturn(List.of(first, second));
        when(equipmentRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE))
                .thenReturn(List.of(equipment(poolId, e1)));
        when(maintenanceRepository
                .findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        List.of(e1), MaintenanceStatus.SCHEDULED, end, start))
                .thenReturn(List.of());

        UUID offboardedEquipmentId = UUID.randomUUID();
        service.assessOffboardingImpact(new com.example.equipment.events.EquipmentOffboardedEvent(
                offboardedEquipmentId, poolId, start));

        verify(notificationService).createNotification(second.getUserId(), second.getId(),
                offboardedEquipmentId, "EQUIPMENT_OFFBOARDED",
                "Your reservation may be affected because equipment was removed from inventory.");
    }

    private Reservation reservation(UUID poolId, Instant start, Instant end,
                                    int quantity, Instant createdAt) {
        return Reservation.builder().id(UUID.randomUUID()).userId(UUID.randomUUID())
                .poolId(poolId).quantity(quantity).startTime(start).endTime(end)
                .createdAt(createdAt).status(ReservationStatus.CONFIRMED).build();
    }

    private EquipmentInstance equipment(UUID poolId, UUID id) {
        return EquipmentInstance.builder().id(id).poolId(poolId)
                .assetTag(id.toString()).status(EquipmentStatus.ACTIVE).build();
    }
}
