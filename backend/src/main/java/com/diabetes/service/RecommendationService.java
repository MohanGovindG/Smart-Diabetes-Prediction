package com.diabetes.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Module 5: Educational Health Recommendation System.
 * Provides general lifestyle guidance only — NOT prescriptions or treatment plans.
 */
@Service
public class RecommendationService {

    public List<String> buildLifestyleSuggestions(
            Integer age,
            BigDecimal bmi,
            boolean familyHistory,
            String activityLevel,
            Integer systolicBp,
            Integer diastolicBp,
            BigDecimal glucose,
            BigDecimal hba1c
    ) {
        List<String> tips = new ArrayList<>();

        tips.add("Maintain a balanced diet rich in vegetables, whole grains, legumes, fiber, and lean proteins.");
        tips.add("Limit sugar-sweetened beverages, refined carbohydrates, and heavily processed snacks.");

        String activity = activityLevel == null ? "MODERATE" : activityLevel.toUpperCase();
        if ("LOW".equals(activity)) {
            tips.add("Gradually incorporate regular physical activity (e.g., brisk walking) as appropriate for your fitness level and medical history.");
        } else if ("MODERATE".equals(activity)) {
            tips.add("Keep up your regular movement routine and consider mixing aerobic activity with light strength training.");
        } else {
            tips.add("Continue your active lifestyle while balancing rest, hydration, and nutrition.");
        }

        if (bmi != null && bmi.doubleValue() >= 23.0) {
            tips.add("Consider discussing healthy, sustainable weight goals with a doctor or registered dietitian (note Asian Indian metabolic thresholds start at BMI 23.0).");
        } else {
            tips.add("Aim to maintain a healthy weight and waist circumference through consistent daily habits.");
        }

        if (familyHistory || (age != null && age >= 35)) {
            tips.add("With age or family history as screening factors, consider periodic preventive check-ups with a healthcare professional.");
        }

        if ((systolicBp != null && systolicBp >= 130) || (diastolicBp != null && diastolicBp >= 80)) {
            tips.add("Monitor blood pressure regularly, reduce excessive sodium intake, and share readings with your physician.");
        }

        if ((glucose != null && glucose.doubleValue() >= 100) || (hba1c != null && hba1c.doubleValue() >= 5.7)) {
            tips.add("Your entered glucose or HbA1c value warrants follow-up with a qualified doctor for proper clinical interpretation and screening.");
        }

        tips.add("These are general educational suggestions, not medical prescriptions or a treatment plan.");
        return tips;
    }
}
