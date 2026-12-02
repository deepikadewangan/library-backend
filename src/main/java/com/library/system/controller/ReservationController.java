package com.library.system.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.system.dto.response.ReservationResponse;
import com.library.system.entity.User;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.UserRepository;
import com.library.system.service.ReservationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

	private final ReservationService reservationService;
	private final UserRepository userRepository;

	@PostMapping("/book/{bookId}")
	public ResponseEntity<ReservationResponse> joinQueue(@PathVariable Long bookId, Authentication authentication) {
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		return ResponseEntity.ok(reservationService.joinQueue(bookId, user.getId()));
	}

	@DeleteMapping("/{reservationId}")
	public ResponseEntity<String> cancelReservation(@PathVariable Long reservationId, Authentication authentication) {
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		reservationService.cancelReservation(reservationId, user.getId());
		return ResponseEntity.ok("Reservation cancelled successfully.");
	}

	@GetMapping("/my")
	public ResponseEntity<List<ReservationResponse>> getMyReservations(Authentication authentication) {
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		return ResponseEntity.ok(reservationService.getUserReservations(user.getId()));
	}

	@GetMapping("/book/{bookId}")
	public ResponseEntity<List<ReservationResponse>> getBookQueue(@PathVariable Long bookId) {
		return ResponseEntity.ok(reservationService.getBookQueue(bookId));
	}
}