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
public interface EquipmentPoolRepository extends JpaRepository<EquipmentPool, UUID> {

    List<EquipmentPool> findByActiveTrue();

    Optional<EquipmentPool> findByName(String name);

    boolean existsByName(String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM EquipmentPool p
            WHERE p.id = :poolId
            """)
    Optional<EquipmentPool> findByIdForUpdate(@Param("poolId") UUID poolId);
}
