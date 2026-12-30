package com.example.equipment.reservation.dto;

import java.time.Instant;
import java.util.UUID;

import com.example.equipment.reservation.Reservation;
import com.example.equipment.reservation.ReservationStatus;

public record ReservationResponse(
        UUID id,
        UUID poolId,
        int quantity,
        Instant startTime,
        Instant endTime,
        ReservationStatus status,
        Instant createdAt
) {
	public static ReservationResponse from(Reservation reservation) {
	    return new ReservationResponse(
	            reservation.getId(),
	            reservation.getPoolId(),
	            reservation.getQuantity(),
	            reservation.getStartTime(),
	            reservation.getEndTime(),
	            reservation.getStatus(),
	            reservation.getCreatedAt()
	    );
	}
}
