package com.example.equipment.reservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    // Retrieve reservations belonging to a user
    List<Reservation> findByUserIdOrderByCreatedAtDesc(UUID userId);

    // Retrieve a reservation only if it belongs to the user
    Optional<Reservation> findByIdAndUserId(UUID reservationId, UUID userId);

    // Find overlapping confirmed reservations in a pool
    @Query("""
            SELECT r
            FROM Reservation r
            WHERE r.poolId = :poolId
              AND r.status = :status
              AND r.startTime < :endTime
              AND r.endTime > :startTime
            """)
    List<Reservation> findOverlappingReservations(@Param("poolId") UUID poolId,
            @Param("status") ReservationStatus status, @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    List<Reservation> findByPoolIdAndStatusAndEndTimeAfterOrderByCreatedAtAsc(UUID poolId, ReservationStatus status,
            Instant startTime);

}
