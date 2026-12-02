package com.library.system.dto.response;

import java.time.LocalDateTime;

import com.library.system.enums.BorrowStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BorrowRecordResponse {
	private Long id;
	private Long userId;
	private String memberName;
	private String memberEmail;
	private Long bookId;
	private String bookTitle;
	private String copyBarcode;
	private LocalDateTime issueDate;
	private LocalDateTime dueDate;
	private LocalDateTime returnDate;
	private BorrowStatus status;
	private double accruedFine;
}