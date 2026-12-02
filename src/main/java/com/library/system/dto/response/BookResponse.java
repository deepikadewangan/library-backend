package com.library.system.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BookResponse {
	private Long id;
	private String isbn;
	private String title;
	private String author;
	private String category;
	private int totalCopies;
	private int availableCopies;
	private long waitingQueueCount;
}