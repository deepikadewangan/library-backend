package com.library.system.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.system.dto.request.BookRequest;
import com.library.system.dto.response.BookResponse;
import com.library.system.entity.Book;
import com.library.system.entity.BookCopy;
import com.library.system.enums.CopyStatus;
import com.library.system.enums.ReservationStatus;
import com.library.system.exception.BusinessRuleException;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.BookCopyRepository;
import com.library.system.repository.BookRepository;
import com.library.system.repository.ReservationQueueRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookService {

	private final BookRepository bookRepository;
	private final BookCopyRepository bookCopyRepository;
	private final ReservationQueueRepository reservationQueueRepository;

	@Transactional
	public BookResponse addBook(BookRequest request) {
		if (bookRepository.existsByIsbn(request.getIsbn())) {
			throw new BusinessRuleException("A book with ISBN " + request.getIsbn() + " already exists.");
		}

		Book book = Book.builder().isbn(request.getIsbn()).title(request.getTitle()).author(request.getAuthor())
				.category(request.getCategory()).totalCopies(request.getCopies()).availableCopies(request.getCopies())
				.build();

		Book savedBook = bookRepository.save(book);

		// Generate individual physical copies with unique barcodes
		for (int i = 1; i <= request.getCopies(); i++) {
			String barcode = savedBook.getIsbn() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
			BookCopy copy = BookCopy.builder().book(savedBook).barcode(barcode).status(CopyStatus.AVAILABLE).build();
			bookCopyRepository.save(copy);
		}

		return mapToResponse(savedBook);
	}

	public List<BookResponse> getAllBooks(String query) {
		List<Book> books = (query == null || query.isBlank()) ? bookRepository.findAll()
				: bookRepository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query);

		return books.stream().map(this::mapToResponse).toList();
	}

	public BookResponse getBookById(Long id) {
		Book book = bookRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Book not found with ID: " + id));
		return mapToResponse(book);
	}

	@Transactional
	public BookResponse addMoreCopies(Long bookId, int additionalCopies) {
		if (additionalCopies < 1) {
			throw new BusinessRuleException("Must add at least 1 copy.");
		}
		Book book = bookRepository.findById(bookId)
				.orElseThrow(() -> new ResourceNotFoundException("Book not found with ID: " + bookId));

		for (int i = 0; i < additionalCopies; i++) {
			String barcode = book.getIsbn() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
			bookCopyRepository
					.save(BookCopy.builder().book(book).barcode(barcode).status(CopyStatus.AVAILABLE).build());
		}

		book.setTotalCopies(book.getTotalCopies() + additionalCopies);
		book.setAvailableCopies(book.getAvailableCopies() + additionalCopies);
		return mapToResponse(bookRepository.save(book));
	}

	public BookResponse mapToResponse(Book book) {
		long queueCount = reservationQueueRepository
				.findByBookIdAndStatusOrderByRequestTimeAsc(book.getId(), ReservationStatus.WAITING).size();

		return BookResponse.builder().id(book.getId()).isbn(book.getIsbn()).title(book.getTitle())
				.author(book.getAuthor()).category(book.getCategory()).totalCopies(book.getTotalCopies())
				.availableCopies(book.getAvailableCopies()).waitingQueueCount(queueCount).build();
	}
}