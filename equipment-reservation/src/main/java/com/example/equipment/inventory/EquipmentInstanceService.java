package com.example.equipment.inventory;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.events.EquipmentOffboardedEvent;
import com.example.equipment.exception.ResourceNotFoundException;
import com.example.equipment.inventory.dto.CreateEquipmentInstanceRequest;
import com.example.equipment.inventory.dto.EquipmentInstanceResponse;

@Service
public class EquipmentInstanceService {

    private final EquipmentPoolRepository poolRepository;
    private final EquipmentInstanceRepository instanceRepository;
    private final ApplicationEventPublisher eventPublisher;

    public EquipmentInstanceService(EquipmentPoolRepository poolRepository,
            EquipmentInstanceRepository instanceRepository, ApplicationEventPublisher eventPublisher) {
        this.poolRepository = poolRepository;
        this.instanceRepository = instanceRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public EquipmentInstanceResponse addEquipment(UUID poolId, CreateEquipmentInstanceRequest request) {

        EquipmentPool pool = poolRepository.findByIdForUpdate(poolId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment pool not found"));

        if (!pool.isActive()) {
            throw new IllegalStateException("Cannot add equipment to an inactive pool");
        }

        String assetTag = request.assetTag().trim();

        if (instanceRepository.existsByAssetTag(assetTag)) {
            throw new IllegalStateException("Asset tag already exists");
        }

        EquipmentInstance instance = EquipmentInstance.builder().poolId(poolId).assetTag(assetTag)
                .status(EquipmentStatus.ACTIVE).build();

        EquipmentInstance saved = instanceRepository.save(instance);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EquipmentInstanceResponse> getEquipment(UUID poolId) {

        if (!poolRepository.existsById(poolId)) {
            throw new ResourceNotFoundException("Equipment pool not found");
        }

        return instanceRepository.findByPoolIdAndStatus(poolId, EquipmentStatus.ACTIVE).stream().map(this::toResponse)
                .toList();
    }

    @Transactional
    public void offboardEquipment(UUID equipmentId) {

        EquipmentInstance instance = instanceRepository.findByIdForUpdate(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found"));

        instance.offboard();

        instanceRepository.save(instance);

        eventPublisher.publishEvent(
                new EquipmentOffboardedEvent(instance.getId(), instance.getPoolId(), instance.getOffboardedAt()));
    }

    private EquipmentInstanceResponse toResponse(EquipmentInstance instance) {

        return new EquipmentInstanceResponse(instance.getId(), instance.getPoolId(), instance.getAssetTag(),
                instance.getStatus(), instance.getCreatedAt(), instance.getOffboardedAt());
    }
}
