package com.diabetes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BmiDtos {

    public record BmiRequest(
            @NotNull(message = "Height (cm) is required")
            @DecimalMin(value = "50.0", message = "Height must be at least 50 cm")
            @DecimalMax(value = "270.0", message = "Height must be 270 cm or less")
            BigDecimal heightCm,

            @NotNull(message = "Weight (kg) is required")
            @DecimalMin(value = "10.0", message = "Weight must be at least 10 kg")
            @DecimalMax(value = "400.0", message = "Weight must be 400 kg or less")
            BigDecimal weightKg,

            Boolean saveToHistory
    ) {}

    public record BmiResponse(
            BigDecimal heightCm,
            BigDecimal weightKg,
            BigDecimal bmi,
            String category,
            String interpretation,
            String asianIndianCategory,
            String asianIndianInterpretation,
            String screeningNote,
            boolean saved,
            Integer assessmentId,
            LocalDateTime assessedAt
    ) {}
}
