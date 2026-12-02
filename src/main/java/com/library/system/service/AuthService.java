package com.library.system.service;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.library.system.dto.request.LoginRequest;
import com.library.system.dto.request.RegisterRequest;
import com.library.system.dto.response.AuthResponse;
import com.library.system.entity.User;
import com.library.system.enums.Role;
import com.library.system.exception.BusinessRuleException;
import com.library.system.exception.ResourceNotFoundException;
import com.library.system.repository.UserRepository;
import com.library.system.security.JwtUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;
	private final AuthenticationManager authenticationManager;

	public AuthResponse register(RegisterRequest request) {
		if (userRepository.existsByEmail(request.getEmail())) {
			throw new BusinessRuleException("Email is already registered.");
		}

		Role assignedRole = (request.getRole() != null) ? request.getRole() : Role.ROLE_MEMBER;

		User user = User.builder().name(request.getName()).email(request.getEmail())
				.password(passwordEncoder.encode(request.getPassword())).role(assignedRole).active(true).build();

		User saved = userRepository.save(user);
		String token = jwtUtil.generateToken(saved.getEmail(), saved.getRole().name(), saved.getId());

		return AuthResponse.builder().token(token).userId(saved.getId()).name(saved.getName()).email(saved.getEmail())
				.role(saved.getRole()).build();
	}

	public AuthResponse login(LoginRequest request) {
		authenticationManager
				.authenticate(new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

		User user = userRepository.findByEmail(request.getEmail())
				.orElseThrow(() -> new ResourceNotFoundException("User not found."));

		String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name(), user.getId());

		return AuthResponse.builder().token(token).userId(user.getId()).name(user.getName()).email(user.getEmail())
				.role(user.getRole()).build();
	}

	public List<User> getAllMembers() {
		return userRepository.findAll().stream().filter(u -> u.getRole() == Role.ROLE_MEMBER)
				.peek(u -> u.setPassword(null)) // Never expose hashed passwords in API responses
				.toList();
	}
}