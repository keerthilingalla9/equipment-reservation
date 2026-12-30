package com.example.equipment.maintenance;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.example.equipment.events.MaintenanceScheduledEvent;
import com.example.equipment.exception.ResourceNotFoundException;
import com.example.equipment.inventory.EquipmentInstance;
import com.example.equipment.inventory.EquipmentInstanceRepository;
import com.example.equipment.inventory.EquipmentStatus;
import com.example.equipment.maintenance.dto.CreateMaintenanceRequest;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {
    @Mock MaintenanceRepository maintenanceRepository;
    @Mock EquipmentInstanceRepository equipmentRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks MaintenanceService service;

    private final UUID equipmentId = UUID.randomUUID();
    private final UUID managerId = UUID.randomUUID();
    private final Instant start = Instant.parse("2026-06-01T10:00:00Z");
    private final Instant end = Instant.parse("2026-06-01T12:00:00Z");

    @Test
    void schedulesMaintenanceAndPublishesDomainEvent() {
        EquipmentInstance equipment = EquipmentInstance.builder().id(equipmentId)
                .poolId(UUID.randomUUID()).status(EquipmentStatus.ACTIVE).build();
        when(equipmentRepository.findById(equipmentId)).thenReturn(Optional.of(equipment));
        when(maintenanceRepository
                .existsByEquipmentInstanceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        equipmentId, MaintenanceStatus.SCHEDULED, end, start)).thenReturn(false);
        when(maintenanceRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.scheduleMaintenance(equipmentId, managerId,
                new CreateMaintenanceRequest(start, end, "Inspection"));

        ArgumentCaptor<MaintenanceScheduledEvent> captor =
                ArgumentCaptor.forClass(MaintenanceScheduledEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(equipmentId, captor.getValue().equipmentId());
        assertEquals(equipment.getPoolId(), captor.getValue().poolId());
        assertEquals(start, captor.getValue().startTime());
        assertEquals(end, captor.getValue().endTime());
    }

    @Test
    void rejectsInvalidMaintenanceRange() {
        assertThrows(IllegalArgumentException.class, () ->
                service.scheduleMaintenance(equipmentId, managerId,
                        new CreateMaintenanceRequest(end, start, "Bad range")));
        verifyNoInteractions(equipmentRepository, maintenanceRepository, eventPublisher);
    }

    @Test
    void rejectsMissingEquipment() {
        when(equipmentRepository.findById(equipmentId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () ->
                service.scheduleMaintenance(equipmentId, managerId,
                        new CreateMaintenanceRequest(start, end, null)));
    }

    @Test
    void rejectsInactiveEquipment() {
        when(equipmentRepository.findById(equipmentId)).thenReturn(Optional.of(
                EquipmentInstance.builder().id(equipmentId).status(EquipmentStatus.OFFBOARDED).build()));
        assertThrows(IllegalStateException.class, () ->
                service.scheduleMaintenance(equipmentId, managerId,
                        new CreateMaintenanceRequest(start, end, null)));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void rejectsOverlappingMaintenance() {
        when(equipmentRepository.findById(equipmentId)).thenReturn(Optional.of(
                EquipmentInstance.builder().id(equipmentId).poolId(UUID.randomUUID())
                        .status(EquipmentStatus.ACTIVE).build()));
        when(maintenanceRepository
                .existsByEquipmentInstanceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        equipmentId, MaintenanceStatus.SCHEDULED, end, start)).thenReturn(true);
        assertThrows(IllegalStateException.class, () ->
                service.scheduleMaintenance(equipmentId, managerId,
                        new CreateMaintenanceRequest(start, end, null)));
        verify(maintenanceRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }
}
