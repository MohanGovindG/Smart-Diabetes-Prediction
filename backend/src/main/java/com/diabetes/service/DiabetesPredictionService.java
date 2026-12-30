package com.diabetes.service;

import com.diabetes.dto.PredictionDtos.AssessmentHistoryItem;
import com.diabetes.dto.PredictionDtos.PredictionRequest;
import com.diabetes.dto.PredictionDtos.PredictionResponse;
import com.diabetes.entity.DiabetesAssessment;
import com.diabetes.entity.User;
import com.diabetes.repository.DiabetesAssessmentRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class DiabetesPredictionService {

    private static final Logger log = LoggerFactory.getLogger(DiabetesPredictionService.class);

    private final RestTemplate restTemplate;
    private final BmiService bmiService;
    private final RecommendationService recommendationService;
    private final DiabetesAssessmentRepository assessmentRepository;
    private final ObjectMapper objectMapper;

    @Value("${ml.service.url:http://localhost:5001}")
    private String mlServiceUrl;

    public DiabetesPredictionService(
            RestTemplate restTemplate,
            BmiService bmiService,
            RecommendationService recommendationService,
            DiabetesAssessmentRepository assessmentRepository,
            ObjectMapper objectMapper
    ) {
        this.restTemplate = restTemplate;
        this.bmiService = bmiService;
        this.recommendationService = recommendationService;
        this.assessmentRepository = assessmentRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public PredictionResponse predictAndSave(User user, PredictionRequest req) {
        BigDecimal bmi;
        if (req.bmi() != null) {
            bmi = req.bmi().setScale(2, RoundingMode.HALF_UP);
        } else if (req.heightCm() != null && req.weightKg() != null) {
            bmi = bmiService.computeBmiValue(req.heightCm(), req.weightKg());
        } else {
            throw new IllegalArgumentException("Provide either BMI directly or both height (cm) and weight (kg).");
        }

        String activity = req.activityLevel().trim().toUpperCase();
        if (!activity.equals("LOW") && !activity.equals("MODERATE") && !activity.equals("HIGH")) {
            activity = "MODERATE";
        }

        String whoCat = bmiService.classifyConventionalWho(bmi);
        String asianCat = bmiService.classifyAsianIndian(bmi);
        List<String> recommendations = recommendationService.buildLifestyleSuggestions(
                req.age(), bmi, Boolean.TRUE.equals(req.familyHistory()), activity,
                req.systolicBP(), req.diastolicBP(), req.glucose(), req.hba1c()
        );

        Map<String, Object> mlPayload = new LinkedHashMap<>();
        mlPayload.put("age", req.age());
        mlPayload.put("bmi", bmi.doubleValue());
        mlPayload.put("familyHistory", Boolean.TRUE.equals(req.familyHistory()));
        mlPayload.put("activityLevel", activity);
        mlPayload.put("systolicBP", req.systolicBP());
        mlPayload.put("diastolicBP", req.diastolicBP());
        mlPayload.put("glucose", req.glucose() != null ? req.glucose().doubleValue() : null);
        mlPayload.put("hba1c", req.hba1c() != null ? req.hba1c().doubleValue() : null);

        boolean predictionAvailable = false;
        BigDecimal riskProb = null;
        String resultLabel = "ML service unavailable";
        String modelVersion = "unavailable";
        String selectedModel = null;
        String datasetSource = null;
        List<String> missingOptional = new ArrayList<>();
        List<String> contributingFactors = new ArrayList<>();
        List<String> nextSteps = new ArrayList<>();
        String disclaimer = "This is an educational model estimate, not a clinical risk category or medical diagnosis.";
        String message = "The Python ML prediction service is currently unreachable. Your BMI and assessment details were still recorded.";

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    mlServiceUrl + "/predict",
                    mlPayload,
                    Map.class
            );
            Map<String, Object> body = response.getBody();
            if (body != null && Boolean.TRUE.equals(body.get("predictionAvailable"))) {
                predictionAvailable = true;
                Object probObj = body.get("riskProbability");
                if (probObj instanceof Number n) {
                    riskProb = BigDecimal.valueOf(n.doubleValue()).setScale(5, RoundingMode.HALF_UP);
                }
                resultLabel = Objects.toString(body.get("result"), "Model estimate");
                modelVersion = Objects.toString(body.get("modelVersion"), "prototype-v1");
                selectedModel = Objects.toString(body.get("selectedModel"), "Scikit-learn model");
                datasetSource = Objects.toString(body.get("datasetSource"), "SYNTHETIC_CLASSROOM_PROTOTYPE");
                if (body.get("missingOptionalFields") instanceof List<?> list) {
                    missingOptional = list.stream().map(Object::toString).toList();
                }
                if (body.get("contributingFactors") instanceof List<?> list) {
                    contributingFactors = list.stream().map(Object::toString).toList();
                }
                if (body.get("nextSteps") instanceof List<?> list) {
                    nextSteps = list.stream().map(Object::toString).toList();
                }
                if (body.get("disclaimer") != null) {
                    disclaimer = body.get("disclaimer").toString();
                }
                message = Objects.toString(body.get("message"), "This is an educational risk estimate, not a diagnosis.");
            }
        } catch (Exception ex) {
            log.warn("Failed to call Python ML service at {}: {}", mlServiceUrl, ex.getMessage());
            nextSteps = List.of(
                    "Start the Python ML service (`python predict.py` in ml-model/) and try again for an estimate.",
                    "Even without the ML service, you can explore BMI insights and nearby hospitals."
            );
        }

        DiabetesAssessment assessment = new DiabetesAssessment();
        assessment.setUser(user);
        assessment.setAge(req.age());
        assessment.setHeightCm(req.heightCm());
        assessment.setWeightKg(req.weightKg());
        assessment.setBmi(bmi);
        assessment.setBmiCategory(whoCat);
        assessment.setAsianIndianBmiCategory(asianCat);
        assessment.setFamilyHistory(Boolean.TRUE.equals(req.familyHistory()));
        assessment.setActivityLevel(activity);
        assessment.setSystolicBp(req.systolicBP());
        assessment.setDiastolicBp(req.diastolicBP());
        assessment.setGlucose(req.glucose());
        assessment.setHba1c(req.hba1c());
        assessment.setRiskProbability(riskProb);
        assessment.setResult(resultLabel);
        assessment.setModelVersion(modelVersion);
        assessment.setContributingFactors(writeFactorsJson(contributingFactors));
        assessment.setAssessmentDate(LocalDateTime.now());
        assessment = assessmentRepository.save(assessment);

        return new PredictionResponse(
                predictionAvailable,
                assessment.getAssessmentId(),
                bmi,
                whoCat,
                asianCat,
                riskProb,
                resultLabel,
                modelVersion,
                selectedModel,
                datasetSource,
                missingOptional,
                contributingFactors,
                recommendations,
                nextSteps,
                disclaimer,
                message,
                assessment.getAssessmentDate()
        );
    }

    public List<AssessmentHistoryItem> getUserHistory(User user) {
        return assessmentRepository.findByUserUserIdOrderByAssessmentDateDesc(user.getUserId())
                .stream()
                .map(this::toHistoryItem)
                .toList();
    }

    public Map<String, Object> getMlHealthStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("mlServiceUrl", mlServiceUrl);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> res = restTemplate.getForObject(mlServiceUrl + "/health", Map.class);
            if (res != null) {
                status.putAll(res);
                status.put("reachable", true);
                return status;
            }
        } catch (Exception ex) {
            status.put("error", ex.getMessage());
        }
        status.put("status", "DOWN");
        status.put("reachable", false);
        status.put("modelLoaded", false);
        return status;
    }

    private AssessmentHistoryItem toHistoryItem(DiabetesAssessment a) {
        return new AssessmentHistoryItem(
                a.getAssessmentId(),
                a.getAge(),
                a.getHeightCm(),
                a.getWeightKg(),
                a.getBmi(),
                a.getBmiCategory(),
                a.getAsianIndianBmiCategory(),
                a.getFamilyHistory(),
                a.getActivityLevel(),
                a.getSystolicBp(),
                a.getDiastolicBp(),
                a.getGlucose(),
                a.getHba1c(),
                a.getRiskProbability(),
                a.getResult(),
                a.getModelVersion(),
                readFactorsJson(a.getContributingFactors()),
                a.getAssessmentDate()
        );
    }

    private String writeFactorsJson(List<String> factors) {
        try {
            return objectMapper.writeValueAsString(factors);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> readFactorsJson(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
