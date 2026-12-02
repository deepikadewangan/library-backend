package com.library.system.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.system.entity.BorrowRecord;
import com.library.system.enums.BorrowStatus;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {
	List<BorrowRecord> findByUserIdOrderByIssueDateDesc(Long userId);

	long countByUserIdAndStatusIn(Long userId, List<BorrowStatus> statuses);

	boolean existsByUserIdAndBookCopyBookIdAndStatusIn(Long userId, Long bookId, List<BorrowStatus> statuses);

	List<BorrowRecord> findByStatusIn(List<BorrowStatus> statuses);
}