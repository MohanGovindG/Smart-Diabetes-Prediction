package com.diabetes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ProfileDtos {

    public record ProfileRequest(
            String fullName,
            String phone,
            LocalDate dateOfBirth,

            @NotNull(message = "Age is required")
            @Min(value = 1, message = "Age must be at least 1")
            @Max(value = 120, message = "Age must be 120 or less")
            Integer age,

            String gender,

            @NotNull(message = "Height (cm) is required")
            @DecimalMin(value = "50.0", message = "Height must be at least 50 cm")
            @DecimalMax(value = "270.0", message = "Height must be 270 cm or less")
            BigDecimal heightCm,

            @NotNull(message = "Weight (kg) is required")
            @DecimalMin(value = "10.0", message = "Weight must be at least 10 kg")
            @DecimalMax(value = "400.0", message = "Weight must be 400 kg or less")
            BigDecimal weightKg,

            @NotNull(message = "Family history selection is required")
            Boolean familyHistory,

            @NotNull(message = "Activity level is required")
            String activityLevel
    ) {}

    public record ProfileResponse(
            Integer userId,
            String fullName,
            String email,
            String phone,
            LocalDate dateOfBirth,
            String role,
            Integer age,
            String gender,
            BigDecimal heightCm,
            BigDecimal weightKg,
            Boolean familyHistory,
            String activityLevel,
            BigDecimal calculatedBmi,
            String bmiCategory,
            String asianIndianBmiCategory,
            LocalDateTime updatedAt
    ) {}
}
