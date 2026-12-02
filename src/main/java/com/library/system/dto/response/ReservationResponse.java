package com.library.system.dto.response;

import java.time.LocalDateTime;

import com.library.system.enums.ReservationStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReservationResponse {
	private Long id;
	private Long bookId;
	private String bookTitle;
	private Long userId;
	private String memberName;
	private LocalDateTime requestTime;
	private ReservationStatus status;
	private int queuePosition; // 1 = front of FIFO queue, 0 if not waiting
	private LocalDateTime expiresAt;
}