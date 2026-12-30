package com.diabetes.controller;

import com.diabetes.dto.PredictionDtos.AssessmentHistoryItem;
import com.diabetes.entity.User;
import com.diabetes.service.AuthService;
import com.diabetes.service.DiabetesPredictionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AuthService authService;
    private final DiabetesPredictionService predictionService;

    public AssessmentController(AuthService authService, DiabetesPredictionService predictionService) {
        this.authService = authService;
        this.predictionService = predictionService;
    }

    @GetMapping("/history")
    public ResponseEntity<List<AssessmentHistoryItem>> history(Authentication auth) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.ok(predictionService.getUserHistory(user));
    }
}
