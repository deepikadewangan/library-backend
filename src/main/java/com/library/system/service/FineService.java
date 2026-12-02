package com.library.system.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.system.dto.response.FineResponse;
import com.library.system.entity.BorrowRecord;
import com.library.system.entity.Fine;
import com.library.system.exception.BusinessRuleException;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.FineRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FineService {

	private final FineRepository fineRepository;

	@Value("${library.daily-fine-amount:10.0}")
	private double dailyFineAmount;

	public double calculateLiveFine(BorrowRecord record) {
		LocalDateTime comparisonTime = (record.getReturnDate() != null) ? record.getReturnDate() : LocalDateTime.now();
		if (!comparisonTime.isAfter(record.getDueDate())) {
			return 0.0;
		}
		long overdueDays = ChronoUnit.DAYS.between(record.getDueDate().toLocalDate(), comparisonTime.toLocalDate());
		// Charge at least 1 day if returned past exact due timestamp on a later
		// day/hour
		if (overdueDays <= 0) {
			overdueDays = 1;
		}
		return overdueDays * dailyFineAmount;
	}

	@Transactional
	public Fine createFineIfOverdue(BorrowRecord record) {
		double amount = calculateLiveFine(record);
		if (amount <= 0) {
			return null;
		}
		Fine fine = Fine.builder().borrowRecord(record).user(record.getUser()).amount(amount).paid(false).build();
		return fineRepository.save(fine);
	}

	public double getTotalUnpaidFines(Long userId) {
		return fineRepository.getTotalUnpaidFineByUserId(userId);
	}

	@Transactional
	public FineResponse payFine(Long fineId) {
		Fine fine = fineRepository.findById(fineId)
				.orElseThrow(() -> new ResourceNotFoundException("Fine not found with ID: " + fineId));

		if (fine.isPaid()) {
			throw new BusinessRuleException("This fine has already been paid.");
		}

		fine.setPaid(true);
		fine.setPaidAt(LocalDateTime.now());
		return mapToResponse(fineRepository.save(fine));
	}

	public List<FineResponse> getUserFines(Long userId) {
		return fineRepository.findByUserIdOrderByIdDesc(userId).stream().map(this::mapToResponse).toList();
	}

	public List<FineResponse> getAllUnpaidFines() {
		return fineRepository.findByPaidFalse().stream().map(this::mapToResponse).toList();
	}

	public FineResponse mapToResponse(Fine fine) {
		return FineResponse.builder().id(fine.getId()).borrowRecordId(fine.getBorrowRecord().getId())
				.bookTitle(fine.getBorrowRecord().getBookCopy().getBook().getTitle()).userId(fine.getUser().getId())
				.memberName(fine.getUser().getName()).amount(fine.getAmount()).paid(fine.isPaid())
				.paidAt(fine.getPaidAt()).build();
	}
}