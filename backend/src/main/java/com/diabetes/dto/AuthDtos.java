package com.diabetes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100, message = "Full name must be under 100 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Please provide a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password,

            @Size(max = 20)
            String phone,

            LocalDate dateOfBirth
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please provide a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record UserSummary(
            Integer userId,
            String fullName,
            String email,
            String phone,
            LocalDate dateOfBirth,
            String role
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user,
            String message
    ) {}
}
