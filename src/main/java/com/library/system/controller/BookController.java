package com.library.system.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.library.system.dto.request.BookRequest;
import com.library.system.dto.response.BookResponse;
import com.library.system.service.BookService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

	private final BookService bookService;

	@GetMapping
	public ResponseEntity<List<BookResponse>> getAllBooks(@RequestParam(required = false) String search) {
		return ResponseEntity.ok(bookService.getAllBooks(search));
	}

	@GetMapping("/{id}")
	public ResponseEntity<BookResponse> getBookById(@PathVariable Long id) {
		return ResponseEntity.ok(bookService.getBookById(id));
	}

	@PostMapping
	public ResponseEntity<BookResponse> addBook(@Valid @RequestBody BookRequest request) {
		return ResponseEntity.ok(bookService.addBook(request));
	}

	@PutMapping("/{id}/copies")
	public ResponseEntity<BookResponse> addMoreCopies(@PathVariable Long id, @RequestParam int count) {
		return ResponseEntity.ok(bookService.addMoreCopies(id, count));
	}
}