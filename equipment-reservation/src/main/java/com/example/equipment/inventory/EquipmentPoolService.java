package com.example.equipment.inventory;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.events.EquipmentPoolOffboardedEvent;
import com.example.equipment.exception.ResourceNotFoundException;
import com.example.equipment.inventory.dto.CreateEquipmentPoolRequest;
import com.example.equipment.inventory.dto.EquipmentPoolResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EquipmentPoolService {

    private final EquipmentPoolRepository poolRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<EquipmentPoolResponse> getAvailablePools() {

        return poolRepository.findByActiveTrue().stream().map(this::toResponse).toList();
    }

    @Transactional
    public EquipmentPoolResponse createPool(CreateEquipmentPoolRequest request) {

        String name = request.name().trim();

        if (poolRepository.existsByName(name)) {
            throw new IllegalStateException("Equipment pool name already exists");
        }

        EquipmentPool pool = EquipmentPool.builder().name(name).description(request.description()).active(true).build();

        EquipmentPool saved = poolRepository.save(pool);

        return toResponse(saved);
    }

    @Transactional
    public void offboardPool(UUID poolId) {

        EquipmentPool pool = poolRepository.findByIdForUpdate(poolId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment pool not found"));

        pool.offboard();

        poolRepository.save(pool);

        eventPublisher.publishEvent(new EquipmentPoolOffboardedEvent(pool.getId(), pool.getOffboardedAt()));
    }

    private EquipmentPoolResponse toResponse(EquipmentPool pool) {

        return new EquipmentPoolResponse(pool.getId(), pool.getName(), pool.getDescription());
    }
}
