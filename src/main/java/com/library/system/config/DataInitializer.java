package com.library.system.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.library.system.dto.request.BookRequest;
import com.library.system.entity.User;
import com.library.system.enums.Role;
import com.library.system.repository.BookRepository;
import com.library.system.repository.UserRepository;
import com.library.system.service.BookService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

	private final UserRepository userRepository;
	private final BookRepository bookRepository;
	private final BookService bookService;
	private final PasswordEncoder passwordEncoder;

	@Override
	public void run(String... args) {
		if (!userRepository.existsByEmail("librarian@library.com")) {
			userRepository.save(User.builder().name("Head Librarian").email("librarian@library.com")
					.password(passwordEncoder.encode("admin123")).role(Role.ROLE_LIBRARIAN).active(true).build());
		}

		if (!userRepository.existsByEmail("member1@library.com")) {
			userRepository.save(User.builder().name("Rahul Sharma").email("member1@library.com")
					.password(passwordEncoder.encode("member123")).role(Role.ROLE_MEMBER).active(true).build());
		}

		if (bookRepository.count() == 0) {
			BookRequest b1 = new BookRequest();
			b1.setIsbn("978-0132350884");
			b1.setTitle("Clean Code");
			b1.setAuthor("Robert C. Martin");
			b1.setCategory("Software Engineering");
			b1.setCopies(2);
			bookService.addBook(b1);

			BookRequest b2 = new BookRequest();
			b2.setIsbn("978-0134685991");
			b2.setTitle("Effective Java");
			b2.setAuthor("Joshua Bloch");
			b2.setCategory("Java");
			b2.setCopies(1); // Ideal for testing reservation queue immediately!
			bookService.addBook(b2);
		}
	}
}