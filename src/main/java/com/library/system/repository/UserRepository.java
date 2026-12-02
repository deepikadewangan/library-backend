package com.library.system.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.system.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);
}