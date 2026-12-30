package com.example.equipment.reservation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.equipment.inventory.EquipmentPool;
import com.example.equipment.inventory.EquipmentPoolRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final EquipmentPoolRepository equipmentPoolRepository;
    private final AvailabilityService availabilityService;

    @Transactional
    public Reservation createReservation(UUID userId, UUID poolId, int quantity, Instant startTime, Instant endTime) {

        // 1. Validate request.
        if (quantity <= 0) {
            throw new IllegalArgumentException("Reservation quantity must be greater than zero");
        }

        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }

        // 2. Lock the equipment pool to prevent concurrent overbooking.
        EquipmentPool pool = equipmentPoolRepository.findByIdForUpdate(poolId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment pool not found"));

        // 3. Ensure the pool is active.
        if (!pool.isActive()) {
            throw new IllegalStateException("Equipment pool is not active");
        }

        // 4. Check available capacity.
        int availableQuantity = availabilityService.getAvailableQuantity(poolId, startTime, endTime);

        if (quantity > availableQuantity) {
            throw new IllegalStateException("Insufficient equipment available. Available: " + availableQuantity);
        }

        // 5. Create reservation.
        Reservation reservation = Reservation.builder().userId(userId).poolId(poolId).quantity(quantity)
                .startTime(startTime).endTime(endTime).status(ReservationStatus.CONFIRMED).build();

        // 6. Save reservation.
        return reservationRepository.save(reservation);
    }

    @Transactional(readOnly = true)
    public List<Reservation> getMyReservations(UUID userId) {
        return reservationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Reservation getMyReservation(UUID reservationId, UUID userId) {

        return reservationRepository.findByIdAndUserId(reservationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found"));
    }

    @Transactional
    public void cancelReservation(UUID reservationId, UUID userId) {

        Reservation reservation = reservationRepository.findByIdAndUserId(reservationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found"));

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Reservation is already cancelled");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
    }

}
