package com.library.system.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.system.dto.request.IssueBookRequest;
import com.library.system.dto.response.BorrowRecordResponse;
import com.library.system.entity.User;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.UserRepository;
import com.library.system.service.CirculationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/circulation")
@RequiredArgsConstructor
public class CirculationController {

	private final CirculationService circulationService;
	private final UserRepository userRepository;

	@PostMapping("/issue")
	public ResponseEntity<BorrowRecordResponse> issueBook(@Valid @RequestBody IssueBookRequest request) {
		return ResponseEntity.ok(circulationService.issueBook(request));
	}

	@PostMapping("/return/{borrowRecordId}")
	public ResponseEntity<BorrowRecordResponse> returnBook(@PathVariable Long borrowRecordId) {
		return ResponseEntity.ok(circulationService.returnBook(borrowRecordId));
	}

	@GetMapping("/my-books")
	public ResponseEntity<List<BorrowRecordResponse>> getMyBorrowedBooks(Authentication authentication) {
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		return ResponseEntity.ok(circulationService.getMemberHistory(user.getId()));
	}

	@GetMapping("/active")
	public ResponseEntity<List<BorrowRecordResponse>> getAllActiveBorrows() {
		return ResponseEntity.ok(circulationService.getAllActiveBorrows());
	}
}