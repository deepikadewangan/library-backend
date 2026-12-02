package com.library.system.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.system.entity.ReservationQueue;
import com.library.system.enums.ReservationStatus;

public interface ReservationQueueRepository extends JpaRepository<ReservationQueue, Long> {
	// Core FIFO queue lookup: earliest requestTime is first in line
	List<ReservationQueue> findByBookIdAndStatusOrderByRequestTimeAsc(Long bookId, ReservationStatus status);

	Optional<ReservationQueue> findFirstByBookIdAndStatusOrderByRequestTimeAsc(Long bookId, ReservationStatus status);

	Optional<ReservationQueue> findByBookIdAndUserIdAndStatusIn(Long bookId, Long userId,
			List<ReservationStatus> statuses);

	List<ReservationQueue> findByUserIdOrderByRequestTimeDesc(Long userId);
}