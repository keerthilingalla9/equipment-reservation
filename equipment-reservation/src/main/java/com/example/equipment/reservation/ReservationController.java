package com.example.equipment.reservation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.equipment.user.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

	private final ReservationService reservationService;

	private final UserRepository userRepository;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Reservation createReservation(@RequestBody CreateReservationRequest request, Authentication authentication) {

		System.out.println("AUTHENTICATED USER: " + authentication.getName());

		UUID userId = getAuthenticatedUserId(authentication);

		System.out.println("RESOLVED DATABASE USER ID: " + userId);

		return reservationService.createReservation(userId, request.poolId(), request.quantity(), request.startTime(),
				request.endTime());
	}

	@GetMapping
	public List<Reservation> getMyReservations(Authentication authentication) {

		System.out.println("LOGGED IN USER: " + authentication.getName());

		UUID userId = getAuthenticatedUserId(authentication);

		System.out.println("DATABASE USER ID: " + userId);

		return reservationService.getMyReservations(userId);
	}

	@GetMapping("/{id}")
	public Reservation getMyReservation(@PathVariable UUID id, Authentication authentication) {

		UUID userId = getAuthenticatedUserId(authentication);

		return reservationService.getMyReservation(id, userId);
	}

	@PatchMapping("/{id}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancelReservation(@PathVariable UUID id, Authentication authentication) {

		System.out.println("LOGGED IN USER: " + authentication.getName());

		UUID userId = getAuthenticatedUserId(authentication);

		System.out.println("DATABASE USER ID: " + userId);

		reservationService.cancelReservation(id, userId);
	}

	private UUID getAuthenticatedUserId(Authentication authentication) {

		return userRepository.findByUsername(authentication.getName()).map(user -> user.getId())
				.orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
	}

	public record CreateReservationRequest(UUID poolId, int quantity, Instant startTime, Instant endTime) {
	}
}
