package com.diabetes.service;

import com.diabetes.dto.BmiDtos.BmiRequest;
import com.diabetes.dto.BmiDtos.BmiResponse;
import com.diabetes.entity.DiabetesAssessment;
import com.diabetes.entity.User;
import com.diabetes.repository.DiabetesAssessmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
public class BmiService {

    private final DiabetesAssessmentRepository assessmentRepository;

    public BmiService(DiabetesAssessmentRepository assessmentRepository) {
        this.assessmentRepository = assessmentRepository;
    }

    public BigDecimal computeBmiValue(BigDecimal heightCm, BigDecimal weightKg) {
        if (heightCm == null || weightKg == null || heightCm.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Height and weight must be positive numbers.");
        }
        BigDecimal heightMeters = heightCm.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
        BigDecimal denom = heightMeters.multiply(heightMeters);
        return weightKg.divide(denom, 2, RoundingMode.HALF_UP);
    }

    public String classifyConventionalWho(BigDecimal bmi) {
        double v = bmi.doubleValue();
        if (v < 18.5) return "Underweight";
        if (v < 25.0) return "Healthy weight (18.5–24.9)";
        if (v < 30.0) return "Overweight (25.0–29.9)";
        return "Obesity (≥30.0)";
    }

    public String interpretConventionalWho(BigDecimal bmi) {
        double v = bmi.doubleValue();
        if (v < 18.5) return "Below the conventional adult healthy-weight range. Consider discussing nutrition with a clinician.";
        if (v < 25.0) return "Within the conventional WHO adult healthy-weight range (18.5–24.9 kg/m²).";
        if (v < 30.0) return "Above the conventional healthy-weight range; balanced nutrition and regular activity are recommended.";
        return "In the conventional obesity range; professional medical guidance for long-term metabolic health is encouraged.";
    }

    public String classifyAsianIndian(BigDecimal bmi) {
        double v = bmi.doubleValue();
        if (v < 18.5) return "Underweight (<18.5)";
        if (v < 23.0) return "Normal (18.5–22.9)";
        if (v < 25.0) return "Overweight / At Risk (23.0–24.9)";
        return "Obese / Higher Metabolic Risk (≥25.0)";
    }

    public String interpretAsianIndian(BigDecimal bmi) {
        double v = bmi.doubleValue();
        if (v < 18.5) return "Below the Asian Indian normal range.";
        if (v < 23.0) return "Within the Asian Indian lower-risk BMI range (18.5–22.9 kg/m²).";
        if (v < 25.0) return "Asian Indian thresholds flag 23.0–24.9 kg/m² as overweight/at-risk because cardiometabolic risk can rise at lower BMI values.";
        return "At or above 25.0 kg/m², Asian Indian consensus guidelines indicate elevated metabolic risk and encourage preventive screening.";
    }

    @Transactional
    public BmiResponse calculate(BmiRequest req, User optionalUser) {
        BigDecimal bmi = computeBmiValue(req.heightCm(), req.weightKg());
        String whoCat = classifyConventionalWho(bmi);
        String whoText = interpretConventionalWho(bmi);
        String indianCat = classifyAsianIndian(bmi);
        String indianText = interpretAsianIndian(bmi);

        boolean shouldSave = Boolean.TRUE.equals(req.saveToHistory()) && optionalUser != null;
        Integer assessmentId = null;
        LocalDateTime now = LocalDateTime.now();

        if (shouldSave) {
            DiabetesAssessment record = new DiabetesAssessment();
            record.setUser(optionalUser);
            record.setHeightCm(req.heightCm());
            record.setWeightKg(req.weightKg());
            record.setBmi(bmi);
            record.setBmiCategory(whoCat);
            record.setAsianIndianBmiCategory(indianCat);
            record.setResult("BMI check only");
            record.setModelVersion("bmi-formula");
            record.setAssessmentDate(now);
            record = assessmentRepository.save(record);
            assessmentId = record.getAssessmentId();
        }

        return new BmiResponse(
                req.heightCm(),
                req.weightKg(),
                bmi,
                whoCat,
                whoText,
                indianCat,
                indianText,
                "Important: BMI alone cannot determine diabetes risk. Combine BMI with age, family history, activity level, blood pressure, and clinical lab screening (FPG/HbA1c).",
                shouldSave,
                assessmentId,
                now
        );
    }
}
