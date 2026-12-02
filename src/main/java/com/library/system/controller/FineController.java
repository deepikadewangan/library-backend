package com.library.system.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.system.dto.response.FineResponse;
import com.library.system.entity.User;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.UserRepository;
import com.library.system.service.FineService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/fines")
@RequiredArgsConstructor
public class FineController {

	private final FineService fineService;
	private final UserRepository userRepository;

	@GetMapping("/my")
	public ResponseEntity<List<FineResponse>> getMyFines(Authentication authentication) {
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		return ResponseEntity.ok(fineService.getUserFines(user.getId()));
	}

	@GetMapping("/unpaid")
	public ResponseEntity<List<FineResponse>> getAllUnpaidFines() {
		return ResponseEntity.ok(fineService.getAllUnpaidFines());
	}

	@PostMapping("/{fineId}/pay")
	public ResponseEntity<FineResponse> payFine(@PathVariable Long fineId) {
		return ResponseEntity.ok(fineService.payFine(fineId));
	}
}