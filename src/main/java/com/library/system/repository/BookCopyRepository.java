package com.library.system.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.system.entity.BookCopy;
import com.library.system.enums.CopyStatus;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {
	Optional<BookCopy> findByBarcode(String barcode);

	Optional<BookCopy> findFirstByBookIdAndStatus(Long bookId, CopyStatus status);

	List<BookCopy> findByBookId(Long bookId);

	long countByBookIdAndStatus(Long bookId, CopyStatus status);
}