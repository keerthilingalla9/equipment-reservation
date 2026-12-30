package com.example.equipment.reservation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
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

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {
    @Mock EquipmentInstanceRepository equipmentRepository;
    @Mock MaintenanceRepository maintenanceRepository;
    @Mock ReservationRepository reservationRepository;
    @InjectMocks AvailabilityService service;

    private final UUID poolId = UUID.randomUUID();
    private final UUID equipment1 = UUID.randomUUID();
    private final UUID equipment2 = UUID.randomUUID();
    private final Instant start = Instant.parse("2026-06-01T10:00:00Z");
    private final Instant end = Instant.parse("2026-06-01T12:00:00Z");

    @BeforeEach
    void setup() {
        lenient().when(equipmentRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE))
                .thenReturn(List.of(instance(equipment1), instance(equipment2)));
        lenient().when(maintenanceRepository
                .findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        List.of(equipment1, equipment2), MaintenanceStatus.SCHEDULED, end, start))
                .thenReturn(List.of());
        lenient().when(reservationRepository.findOverlappingReservations(
                poolId, ReservationStatus.CONFIRMED, start, end)).thenReturn(List.of());
    }

    @Test
    void returnsAllActiveEquipmentWhenNoReservationsOrMaintenance() {
        assertEquals(2, service.getAvailableQuantity(poolId, start, end));
    }

    @Test
    void subtractsReservationQuantityAcrossWholeRequestedInterval() {
        lenient().when(reservationRepository.findOverlappingReservations(
                poolId, ReservationStatus.CONFIRMED, start, end))
                .thenReturn(List.of(reservation(1, start.plusSeconds(600), end.minusSeconds(600))));
        assertEquals(1, service.getAvailableQuantity(poolId, start, end));
    }

    @Test
    void availabilityUsesMinimumCapacityAcrossTimeSegments() {
        Instant middle = start.plusSeconds(3600);
        lenient().when(reservationRepository.findOverlappingReservations(
                poolId, ReservationStatus.CONFIRMED, start, end))
                .thenReturn(List.of(reservation(2, middle, end)));
        assertEquals(0, service.getAvailableQuantity(poolId, start, end));
    }

    @Test
    void subtractsDistinctEquipmentUnderMaintenance() {
        MaintenanceWindow maintenance = MaintenanceWindow.builder()
                .equipmentInstanceId(equipment1)
                .startTime(start)
                .endTime(end)
                .status(MaintenanceStatus.SCHEDULED)
                .build();
        lenient().when(maintenanceRepository
                .findByEquipmentInstanceIdInAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        List.of(equipment1, equipment2), MaintenanceStatus.SCHEDULED, end, start))
                .thenReturn(List.of(maintenance));
        assertEquals(1, service.getAvailableQuantity(poolId, start, end));
    }

    @Test
    void doesNotCountReservationThatEndsAtRequestedStart() {
        lenient().when(reservationRepository.findOverlappingReservations(
                poolId, ReservationStatus.CONFIRMED, start, end)).thenReturn(List.of());
        assertEquals(2, service.getAvailableQuantity(poolId, start, end));
    }

    @Test
    void returnsZeroWhenNoActiveEquipment() {
        lenient().when(equipmentRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE))
                .thenReturn(List.of());
        assertEquals(0, service.getAvailableQuantity(poolId, start, end));
        verifyNoInteractions(maintenanceRepository);
    }

    @Test
    void rejectsNullOrInvalidInterval() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getAvailableQuantity(poolId, null, end));
        assertThrows(IllegalArgumentException.class,
                () -> service.getAvailableQuantity(poolId, end, start));
    }

    private EquipmentInstance instance(UUID id) {
        return EquipmentInstance.builder().id(id).poolId(poolId)
                .assetTag(id.toString()).status(EquipmentStatus.ACTIVE).build();
    }

    private Reservation reservation(int quantity, Instant from, Instant to) {
        return Reservation.builder().id(UUID.randomUUID()).poolId(poolId)
                .userId(UUID.randomUUID()).quantity(quantity)
                .startTime(from).endTime(to).status(ReservationStatus.CONFIRMED).build();
    }
}
