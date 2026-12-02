package com.library.system.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BookRequest {
	@NotBlank(message = "ISBN is required")
	private String isbn;

	@NotBlank(message = "Title is required")
	private String title;

	@NotBlank(message = "Author is required")
	private String author;

	@NotBlank(message = "Category is required")
	private String category;

	@Min(value = 1, message = "At least 1 copy is required")
	private int copies;
}