package com.example.equipment.inventory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EquipmentInstanceRepository extends JpaRepository<EquipmentInstance, UUID> {

    List<EquipmentInstance> findByPoolId(UUID poolId);

    List<EquipmentInstance> findByPoolIdAndStatus(UUID poolId, EquipmentStatus status);

    Optional<EquipmentInstance> findByAssetTag(String assetTag);

    boolean existsByAssetTag(String assetTag);

    long countByPoolIdAndStatus(UUID poolId, EquipmentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e
            FROM EquipmentInstance e
            WHERE e.id = :id
            """)
    Optional<EquipmentInstance> findByIdForUpdate(@Param("id") UUID id);
}
