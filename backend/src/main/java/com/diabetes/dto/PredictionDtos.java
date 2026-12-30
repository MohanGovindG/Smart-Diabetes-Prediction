package com.diabetes.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class PredictionDtos {

    public record PredictionRequest(
            @NotNull(message = "Age is required")
            @Min(value = 1, message = "Age must be at least 1")
            @Max(value = 120, message = "Age must be 120 or less")
            Integer age,

            @DecimalMin(value = "50.0", message = "Height must be at least 50 cm")
            @DecimalMax(value = "270.0", message = "Height must be 270 cm or less")
            BigDecimal heightCm,

            @DecimalMin(value = "10.0", message = "Weight must be at least 10 kg")
            @DecimalMax(value = "400.0", message = "Weight must be 400 kg or less")
            BigDecimal weightKg,

            @DecimalMin(value = "8.0", message = "BMI must be at least 8")
            @DecimalMax(value = "90.0", message = "BMI must be 90 or less")
            BigDecimal bmi,

            @NotNull(message = "Family history is required")
            Boolean familyHistory,

            @Min(value = 60, message = "Systolic BP seems too low")
            @Max(value = 260, message = "Systolic BP seems too high")
            Integer systolicBP,

            @Min(value = 30, message = "Diastolic BP seems too low")
            @Max(value = 180, message = "Diastolic BP seems too high")
            Integer diastolicBP,

            @NotBlank(message = "Physical activity level is required")
            String activityLevel,

            @DecimalMin(value = "30.0", message = "Fasting glucose seems too low")
            @DecimalMax(value = "600.0", message = "Fasting glucose seems too high")
            BigDecimal glucose,

            @DecimalMin(value = "3.0", message = "HbA1c seems too low")
            @DecimalMax(value = "20.0", message = "HbA1c seems too high")
            BigDecimal hba1c
    ) {}

    public record PredictionResponse(
            boolean predictionAvailable,
            Integer assessmentId,
            BigDecimal bmi,
            String bmiCategory,
            String asianIndianBmiCategory,
            BigDecimal riskProbability,
            String result,
            String modelVersion,
            String selectedModel,
            String datasetSource,
            List<String> missingOptionalFields,
            List<String> contributingFactors,
            List<String> recommendations,
            List<String> nextSteps,
            String disclaimer,
            String message,
            LocalDateTime assessmentDate
    ) {}

    public record AssessmentHistoryItem(
            Integer assessmentId,
            Integer age,
            BigDecimal heightCm,
            BigDecimal weightKg,
            BigDecimal bmi,
            String bmiCategory,
            String asianIndianBmiCategory,
            Boolean familyHistory,
            String activityLevel,
            Integer systolicBP,
            Integer diastolicBP,
            BigDecimal glucose,
            BigDecimal hba1c,
            BigDecimal riskProbability,
            String result,
            String modelVersion,
            List<String> contributingFactors,
            LocalDateTime assessmentDate
    ) {}
}
