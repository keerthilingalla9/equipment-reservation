package com.example.equipment.inventory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.example.equipment.events.EquipmentOffboardedEvent;
import com.example.equipment.exception.ResourceNotFoundException;
import com.example.equipment.inventory.dto.CreateEquipmentInstanceRequest;

@ExtendWith(MockitoExtension.class)
class EquipmentInstanceServiceTest {
    @Mock EquipmentPoolRepository poolRepository;
    @Mock EquipmentInstanceRepository instanceRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks EquipmentInstanceService service;

    private final UUID poolId = UUID.randomUUID();

    @Test
    void addsEquipmentToActivePool() {
        when(poolRepository.findByIdForUpdate(poolId)).thenReturn(Optional.of(
                EquipmentPool.builder().id(poolId).active(true).build()));
        when(instanceRepository.existsByAssetTag("HAM-1")).thenReturn(false);
        when(instanceRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = service.addEquipment(poolId, new CreateEquipmentInstanceRequest(" HAM-1 "));

        assertEquals("HAM-1", result.assetTag());
        assertEquals(poolId, result.poolId());
        assertEquals(EquipmentStatus.ACTIVE, result.status());
    }

    @Test
    void rejectsDuplicateAssetTag() {
        when(poolRepository.findByIdForUpdate(poolId)).thenReturn(Optional.of(
                EquipmentPool.builder().id(poolId).active(true).build()));
        when(instanceRepository.existsByAssetTag("HAM-1")).thenReturn(true);
        assertThrows(IllegalStateException.class, () ->
                service.addEquipment(poolId, new CreateEquipmentInstanceRequest("HAM-1")));
        verify(instanceRepository, never()).save(any());
    }

    @Test
    void rejectsAddingEquipmentToInactivePool() {
        when(poolRepository.findByIdForUpdate(poolId)).thenReturn(Optional.of(
                EquipmentPool.builder().id(poolId).active(false).build()));
        assertThrows(IllegalStateException.class, () ->
                service.addEquipment(poolId, new CreateEquipmentInstanceRequest("HAM-1")));
    }

    @Test
    void offboardsEquipmentAndPublishesEvent() {
        UUID equipmentId = UUID.randomUUID();
        when(instanceRepository.findByIdForUpdate(equipmentId)).thenReturn(Optional.of(
                EquipmentInstance.builder().id(equipmentId).poolId(poolId)
                        .status(EquipmentStatus.ACTIVE).build()));
        service.offboardEquipment(equipmentId);
        verify(instanceRepository).save(any(EquipmentInstance.class));
        verify(eventPublisher).publishEvent(any(EquipmentOffboardedEvent.class));
    }

    @Test
    void rejectsUnknownEquipmentWhenOffboarding() {
        UUID equipmentId = UUID.randomUUID();
        when(instanceRepository.findByIdForUpdate(equipmentId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.offboardEquipment(equipmentId));
        verifyNoInteractions(eventPublisher);
    }
}
