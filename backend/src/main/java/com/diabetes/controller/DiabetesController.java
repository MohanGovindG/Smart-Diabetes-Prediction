package com.diabetes.controller;

import com.diabetes.dto.PredictionDtos.PredictionRequest;
import com.diabetes.dto.PredictionDtos.PredictionResponse;
import com.diabetes.entity.User;
import com.diabetes.service.AuthService;
import com.diabetes.service.DiabetesPredictionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/diabetes")
public class DiabetesController {

    private final AuthService authService;
    private final DiabetesPredictionService predictionService;

    public DiabetesController(AuthService authService, DiabetesPredictionService predictionService) {
        this.authService = authService;
        this.predictionService = predictionService;
    }

    @PostMapping("/predict")
    public ResponseEntity<PredictionResponse> predict(
            Authentication auth,
            @Valid @RequestBody PredictionRequest request
    ) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.ok(predictionService.predictAndSave(user, request));
    }
}
