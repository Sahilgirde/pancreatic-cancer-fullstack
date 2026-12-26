package com.medical.pancreatic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank @Size(max = 120) String fullName,
            String specialization
    ) {}

    public record UserInfo(
            Long id,
            String username,
            String email,
            String fullName,
            String role,
            String specialization
    ) {}

    public record AuthResponse(
            String token,
            String tokenType,
            UserInfo user
    ) {}
}

