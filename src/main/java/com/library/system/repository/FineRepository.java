package com.library.system.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.system.entity.Fine;

public interface FineRepository extends JpaRepository<Fine, Long> {
	List<Fine> findByUserIdOrderByIdDesc(Long userId);

	List<Fine> findByPaidFalse();

	Optional<Fine> findByBorrowRecordId(Long borrowRecordId);

	@Query("SELECT COALESCE(SUM(f.amount), 0) FROM Fine f WHERE f.user.id = :userId AND f.paid = false")
	double getTotalUnpaidFineByUserId(@Param("userId") Long userId);
}