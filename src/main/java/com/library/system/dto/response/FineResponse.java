package com.library.system.dto.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FineResponse {
	private Long id;
	private Long borrowRecordId;
	private String bookTitle;
	private Long userId;
	private String memberName;
	private double amount;
	private boolean paid;
	private LocalDateTime paidAt;
}