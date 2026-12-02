package com.library.system.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.system.dto.request.IssueBookRequest;
import com.library.system.dto.response.BorrowRecordResponse;
import com.library.system.entity.Book;
import com.library.system.entity.BookCopy;
import com.library.system.entity.BorrowRecord;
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
public class CirculationService {

	private final BorrowRecordRepository borrowRecordRepository;
	private final BookRepository bookRepository;
	private final BookCopyRepository bookCopyRepository;
	private final UserRepository userRepository;
	private final ReservationQueueRepository reservationQueueRepository;
	private final ReservationService reservationService;
	private final FineService fineService;

	@Value("${library.max-books-per-member:3}")
	private int maxBooksPerMember;

	@Value("${library.loan-duration-days:14}")
	private int loanDurationDays;

	@Value("${library.max-unpaid-fine-threshold:100.0}")
	private double maxUnpaidFineThreshold;

	@Transactional
	public BorrowRecordResponse issueBook(IssueBookRequest request) {
		User member = userRepository.findById(request.getMemberId())
				.orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + request.getMemberId()));

		Book book = bookRepository.findById(request.getBookId())
				.orElseThrow(() -> new ResourceNotFoundException("Book not found with ID: " + request.getBookId()));

		// Rule 1: Check unpaid fines threshold
		double unpaidFines = fineService.getTotalUnpaidFines(member.getId());
		if (unpaidFines >= maxUnpaidFineThreshold) {
			throw new BusinessRuleException("Cannot issue book. Member has ₹" + unpaidFines
					+ " in unpaid fines (limit: ₹" + maxUnpaidFineThreshold + ").");
		}

		// Rule 2: Check max active borrowed books limit
		long activeBorrows = borrowRecordRepository.countByUserIdAndStatusIn(member.getId(),
				List.of(BorrowStatus.ISSUED, BorrowStatus.OVERDUE));
		if (activeBorrows >= maxBooksPerMember) {
			throw new BusinessRuleException("Borrow limit reached. Member already has " + activeBorrows
					+ " active books (max: " + maxBooksPerMember + ").");
		}

		// Rule 3: Prevent issuing duplicate copy of the same title to the same member
		boolean alreadyHasBook = borrowRecordRepository.existsByUserIdAndBookCopyBookIdAndStatusIn(member.getId(),
				book.getId(), List.of(BorrowStatus.ISSUED, BorrowStatus.OVERDUE));
		if (alreadyHasBook) {
			throw new BusinessRuleException("Member already has an active copy of '" + book.getTitle() + "'.");
		}

		// Rule 4: Check if member holds an active READY_FOR_PICKUP reservation for this
		// book
		Optional<ReservationQueue> activeReservation = reservationQueueRepository.findByBookIdAndUserIdAndStatusIn(
				book.getId(), member.getId(), List.of(ReservationStatus.READY_FOR_PICKUP));

		BookCopy copyToIssue;
		if (activeReservation.isPresent()) {
			// Fulfill the reserved copy held for this member
			copyToIssue = bookCopyRepository.findFirstByBookIdAndStatus(book.getId(), CopyStatus.RESERVED).orElseThrow(
					() -> new BusinessRuleException("Reserved copy state mismatch. Contact administrator."));

			ReservationQueue reservation = activeReservation.get();
			reservation.setStatus(ReservationStatus.FULFILLED);
			reservationQueueRepository.save(reservation);
		} else {
			// Otherwise, grab a regular AVAILABLE copy
			if (book.getAvailableCopies() <= 0) {
				throw new BusinessRuleException(
						"No available copies for '" + book.getTitle() + "'. Member should join the reservation queue.");
			}
			copyToIssue = bookCopyRepository.findFirstByBookIdAndStatus(book.getId(), CopyStatus.AVAILABLE)
					.orElseThrow(() -> new BusinessRuleException("No physical available copy found."));

			book.setAvailableCopies(book.getAvailableCopies() - 1);
			bookRepository.save(book);
		}

		copyToIssue.setStatus(CopyStatus.ISSUED);
		bookCopyRepository.save(copyToIssue);

		LocalDateTime now = LocalDateTime.now();
		BorrowRecord record = BorrowRecord.builder().user(member).bookCopy(copyToIssue).issueDate(now)
				.dueDate(now.plusDays(loanDurationDays)).status(BorrowStatus.ISSUED).build();

		return mapToResponse(borrowRecordRepository.save(record));
	}

	@Transactional
	public BorrowRecordResponse returnBook(Long borrowRecordId) {
		BorrowRecord record = borrowRecordRepository.findById(borrowRecordId)
				.orElseThrow(() -> new ResourceNotFoundException("Borrow record not found with ID: " + borrowRecordId));

		if (record.getStatus() == BorrowStatus.RETURNED) {
			throw new BusinessRuleException("This book has already been returned.");
		}

		LocalDateTime now = LocalDateTime.now();
		record.setReturnDate(now);
		record.setStatus(BorrowStatus.RETURNED);
		borrowRecordRepository.save(record);

		// 1. Calculate & persist overdue fine if returned past due date
		fineService.createFineIfOverdue(record);

		// 2. Check FIFO reservation queue for this book
		BookCopy returnedCopy = record.getBookCopy();
		Book book = returnedCopy.getBook();

		boolean assignedToQueue = reservationService.assignReturnedCopyToNextInQueue(book, returnedCopy);
		if (!assignedToQueue) {
			// No one waiting in queue -> mark copy AVAILABLE and increment stock
			returnedCopy.setStatus(CopyStatus.AVAILABLE);
			bookCopyRepository.save(returnedCopy);

			book.setAvailableCopies(book.getAvailableCopies() + 1);
			bookRepository.save(book);
		}

		return mapToResponse(record);
	}

	public List<BorrowRecordResponse> getMemberHistory(Long userId) {
		return borrowRecordRepository.findByUserIdOrderByIssueDateDesc(userId).stream().map(this::mapToResponse)
				.toList();
	}

	public List<BorrowRecordResponse> getAllActiveBorrows() {
		return borrowRecordRepository.findByStatusIn(List.of(BorrowStatus.ISSUED, BorrowStatus.OVERDUE)).stream()
				.map(this::mapToResponse).toList();
	}

	public BorrowRecordResponse mapToResponse(BorrowRecord record) {
		double fine = fineService.calculateLiveFine(record);
		BorrowStatus displayStatus = record.getStatus();
		if (displayStatus == BorrowStatus.ISSUED && LocalDateTime.now().isAfter(record.getDueDate())) {
			displayStatus = BorrowStatus.OVERDUE;
		}

		return BorrowRecordResponse.builder().id(record.getId()).userId(record.getUser().getId())
				.memberName(record.getUser().getName()).memberEmail(record.getUser().getEmail())
				.bookId(record.getBookCopy().getBook().getId()).bookTitle(record.getBookCopy().getBook().getTitle())
				.copyBarcode(record.getBookCopy().getBarcode()).issueDate(record.getIssueDate())
				.dueDate(record.getDueDate()).returnDate(record.getReturnDate()).status(displayStatus).accruedFine(fine)
				.build();
	}
}