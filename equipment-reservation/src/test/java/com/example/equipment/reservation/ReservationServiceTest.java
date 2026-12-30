package com.example.equipment.reservation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.equipment.inventory.EquipmentPool;
import com.example.equipment.inventory.EquipmentPoolRepository;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {
    @Mock ReservationRepository reservationRepository;
    @Mock EquipmentPoolRepository poolRepository;
    @Mock AvailabilityService availabilityService;
    @InjectMocks ReservationService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID poolId = UUID.randomUUID();
    private final Instant start = Instant.parse("2026-06-01T10:00:00Z");
    private final Instant end = Instant.parse("2026-06-01T12:00:00Z");

    @Test
    void createsConfirmedReservationWhenCapacityIsSufficient() {
        EquipmentPool pool = EquipmentPool.builder().id(poolId).name("Hammers").active(true).build();
        when(poolRepository.findByIdForUpdate(poolId)).thenReturn(Optional.of(pool));
        when(availabilityService.getAvailableQuantity(poolId, start, end)).thenReturn(2);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        Reservation saved = service.createReservation(userId, poolId, 2, start, end);

        assertEquals(userId, saved.getUserId());
        assertEquals(poolId, saved.getPoolId());
        assertEquals(2, saved.getQuantity());
        assertEquals(ReservationStatus.CONFIRMED, saved.getStatus());
        verify(poolRepository).findByIdForUpdate(poolId);
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void rejectsZeroOrNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(userId, poolId, 0, start, end));
        assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(userId, poolId, -1, start, end));
        verifyNoInteractions(poolRepository, availabilityService, reservationRepository);
    }

    @Test
    void rejectsInvalidTimeRange() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(userId, poolId, 1, end, start));
        assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(userId, poolId, 1, start, start));
        verifyNoInteractions(poolRepository);
    }

    @Test
    void rejectsUnknownPool() {
        when(poolRepository.findByIdForUpdate(poolId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createReservation(userId, poolId, 1, start, end));
        verifyNoInteractions(availabilityService, reservationRepository);
    }

    @Test
    void rejectsInactivePool() {
        when(poolRepository.findByIdForUpdate(poolId))
                .thenReturn(Optional.of(EquipmentPool.builder().id(poolId).name("Hammers").active(false).build()));
        assertThrows(IllegalStateException.class,
                () -> service.createReservation(userId, poolId, 1, start, end));
        verifyNoInteractions(availabilityService, reservationRepository);
    }

    @Test
    void rejectsInsufficientCapacity() {
        when(poolRepository.findByIdForUpdate(poolId))
                .thenReturn(Optional.of(EquipmentPool.builder().id(poolId).name("Hammers").active(true).build()));
        when(availabilityService.getAvailableQuantity(poolId, start, end)).thenReturn(1);
        assertThrows(IllegalStateException.class,
                () -> service.createReservation(userId, poolId, 2, start, end));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void listsOnlyCurrentUsersReservations() {
        service.getMyReservations(userId);
        verify(reservationRepository).findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Test
    void cannotReadOrCancelAnotherUsersReservation() {
        UUID reservationId = UUID.randomUUID();
        when(reservationRepository.findByIdAndUserId(reservationId, userId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.getMyReservation(reservationId, userId));
        assertThrows(IllegalArgumentException.class,
                () -> service.cancelReservation(reservationId, userId));
    }

    @Test
    void cancelsOwnedReservationAndRejectsRepeatedCancellation() {
        UUID reservationId = UUID.randomUUID();
        Reservation reservation = Reservation.builder().id(reservationId).userId(userId)
                .status(ReservationStatus.CONFIRMED).build();
        when(reservationRepository.findByIdAndUserId(reservationId, userId))
                .thenReturn(Optional.of(reservation));
        service.cancelReservation(reservationId, userId);
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());

        reservation.setStatus(ReservationStatus.CANCELLED);
        assertThrows(IllegalStateException.class,
                () -> service.cancelReservation(reservationId, userId));
    }
}
