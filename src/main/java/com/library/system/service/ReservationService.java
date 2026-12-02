package com.library.system.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.system.dto.response.ReservationResponse;
import com.library.system.entity.Book;
import com.library.system.entity.BookCopy;
import com.library.system.entity.ReservationQueue;
import com.library.system.entity.User;
import com.library.system.enums.BorrowStatus;
import com.library.system.enums.CopyStatus;
import com.library.system.enums.ReservationStatus;
import com.library.system.exception.BusinessRuleException;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.BookCopyRepository;
import com.library.system.repository.BookRepository;
import com.library.system.repository.BorrowRecordRepository;
import com.library.system.repository.ReservationQueueRepository;
import com.library.system.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationService {

	private final ReservationQueueRepository reservationQueueRepository;
	private final BookRepository bookRepository;
	private final BookCopyRepository bookCopyRepository;
	private final UserRepository userRepository;
	private final BorrowRecordRepository borrowRecordRepository;

	@Value("${library.reservation-hold-hours:48}")
	private int reservationHoldHours;

	@Transactional
	public ReservationResponse joinQueue(Long bookId, Long userId) {
		Book book = bookRepository.findById(bookId)
				.orElseThrow(() -> new ResourceNotFoundException("Book not found with ID: " + bookId));
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

		// 1. Only allow queue join when no copies are immediately available
		if (book.getAvailableCopies() > 0) {
			throw new BusinessRuleException(
					"Copies are currently available. You can borrow this book directly without joining the queue.");
		}

		// 2. Prevent reserving a book the user currently holds
		boolean alreadyBorrowed = borrowRecordRepository.existsByUserIdAndBookCopyBookIdAndStatusIn(userId, bookId,
				List.of(BorrowStatus.ISSUED, BorrowStatus.OVERDUE));
		if (alreadyBorrowed) {
			throw new BusinessRuleException("You already have a copy of this book checked out.");
		}

		// 3. Prevent duplicate active queue entry
		Optional<ReservationQueue> existing = reservationQueueRepository.findByBookIdAndUserIdAndStatusIn(bookId,
				userId, List.of(ReservationStatus.WAITING, ReservationStatus.READY_FOR_PICKUP));
		if (existing.isPresent()) {
			throw new BusinessRuleException("You are already in the reservation queue for this book.");
		}

		ReservationQueue entry = ReservationQueue.builder().book(book).user(user).status(ReservationStatus.WAITING)
				.build();

		ReservationQueue saved = reservationQueueRepository.save(entry);
		return mapToResponse(saved);
	}

	@Transactional
	public void cancelReservation(Long reservationId, Long userId) {
		ReservationQueue reservation = reservationQueueRepository.findById(reservationId)
				.orElseThrow(() -> new ResourceNotFoundException("Reservation not found."));

		if (!reservation.getUser().getId().equals(userId)) {
			throw new BusinessRuleException("You can only cancel your own reservation.");
		}

		ReservationStatus previousStatus = reservation.getStatus();
		reservation.setStatus(ReservationStatus.CANCELLED);
		reservationQueueRepository.save(reservation);

		// If the book copy was already held for this user (READY_FOR_PICKUP), pass it
		// to the next person in FIFO queue
		if (previousStatus == ReservationStatus.READY_FOR_PICKUP) {
			Book book = reservation.getBook();
			BookCopy reservedCopy = bookCopyRepository.findFirstByBookIdAndStatus(book.getId(), CopyStatus.RESERVED)
					.orElse(null);
			if (reservedCopy != null) {
				boolean reassigned = assignReturnedCopyToNextInQueue(book, reservedCopy);
				if (!reassigned) {
					reservedCopy.setStatus(CopyStatus.AVAILABLE);
					bookCopyRepository.save(reservedCopy);
					book.setAvailableCopies(book.getAvailableCopies() + 1);
					bookRepository.save(book);
				}
			}
		}
	}

	/**
	 * Called automatically when a copy is returned. Pops the earliest WAITING
	 * member (FIFO) and holds the copy for them.
	 * 
	 * @return true if assigned to a waiting member, false if queue is empty.
	 */
	@Transactional
	public boolean assignReturnedCopyToNextInQueue(Book book, BookCopy returnedCopy) {
		Optional<ReservationQueue> nextInLine = reservationQueueRepository
				.findFirstByBookIdAndStatusOrderByRequestTimeAsc(book.getId(), ReservationStatus.WAITING);

		if (nextInLine.isPresent()) {
			ReservationQueue reservation = nextInLine.get();
			reservation.setStatus(ReservationStatus.READY_FOR_PICKUP);
			reservation.setExpiresAt(LocalDateTime.now().plusHours(reservationHoldHours));
			reservationQueueRepository.save(reservation);

			returnedCopy.setStatus(CopyStatus.RESERVED);
			bookCopyRepository.save(returnedCopy);
			return true;
		}
		return false;
	}

	public List<ReservationResponse> getUserReservations(Long userId) {
		return reservationQueueRepository.findByUserIdOrderByRequestTimeDesc(userId).stream().map(this::mapToResponse)
				.toList();
	}

	public List<ReservationResponse> getBookQueue(Long bookId) {
		return reservationQueueRepository.findByBookIdAndStatusOrderByRequestTimeAsc(bookId, ReservationStatus.WAITING)
				.stream().map(this::mapToResponse).toList();
	}

	public ReservationResponse mapToResponse(ReservationQueue reservation) {
		int position = 0;
		if (reservation.getStatus() == ReservationStatus.WAITING) {
			List<ReservationQueue> queue = reservationQueueRepository.findByBookIdAndStatusOrderByRequestTimeAsc(
					reservation.getBook().getId(), ReservationStatus.WAITING);
			for (int i = 0; i < queue.size(); i++) {
				if (queue.get(i).getId().equals(reservation.getId())) {
					position = i + 1;
					break;
				}
			}
		}

		return ReservationResponse.builder().id(reservation.getId()).bookId(reservation.getBook().getId())
				.bookTitle(reservation.getBook().getTitle()).userId(reservation.getUser().getId())
				.memberName(reservation.getUser().getName()).requestTime(reservation.getRequestTime())
				.status(reservation.getStatus()).queuePosition(position).expiresAt(reservation.getExpiresAt()).build();
	}
}