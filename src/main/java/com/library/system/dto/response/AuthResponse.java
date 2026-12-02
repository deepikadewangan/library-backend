package com.library.system.dto.response;

import com.library.system.enums.Role;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class AuthResponse {
	private String token;
	private Long userId;
	private String name;
	private String email;
	private Role role;
}